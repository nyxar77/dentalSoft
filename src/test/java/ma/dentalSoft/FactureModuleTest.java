package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.CaisseSummaryDTO;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.dto.FactureDetailsDTO;
import ma.dentalSoft.dto.PaiementDTO;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.FactureRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.repository.api.PatientRepo;
import ma.dentalSoft.service.impl.FactureServiceImpl;
import ma.dentalSoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalSoft.service.validation.FactureValidator;
import ma.dentalSoft.ui.controllers.FactureController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FactureModuleTest {

    @Test
    void computesResteAPayerAndDeterminesStatutCorrectly() {
        var total = new BigDecimal("500.00");

        assertEquals(StatutFacture.NON_PAYEE, FactureValidator.determinerStatut(total, BigDecimal.ZERO));
        assertEquals(StatutFacture.PARTIELLE, FactureValidator.determinerStatut(total, new BigDecimal("200.00")));
        assertEquals(StatutFacture.PAYEE, FactureValidator.determinerStatut(total, new BigDecimal("500.00")));

        var facture = Facture.builder()
                .id(1L)
                .montantTotal(total)
                .montantPaye(new BigDecimal("150.00"))
                .date(LocalDate.of(2026, 12, 4))
                .statut(StatutFacture.PARTIELLE)
                .idConsultation(10L)
                .build();

        assertEquals(new BigDecimal("350.00"), facture.getResteAPayer());
    }

    @Test
    void rejectsOverpaymentAndInvalidPaiementAmounts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> FactureValidator.validateMontants(new BigDecimal("300.00"), new BigDecimal("350.00"))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> FactureValidator.validatePaiementRequest(new PaiementDTO(1L, BigDecimal.ZERO))
        );
    }

    @Test
    void createsFactureAndPreventsDuplicateConsultationBilling() {
        var repo = new InMemoryFactureRepo();
        var service = new FactureServiceImpl(repo);
        var controller = new FactureController(service);

        var created = controller.creerFacture(
                new FactureCreateDTO(42L, new BigDecimal("800.00"), LocalDate.of(2026, 12, 4))
        );

        assertNotNull(created.getId());
        assertEquals(StatutFacture.NON_PAYEE, created.getStatut());
        assertEquals(new BigDecimal("800.00"), created.getResteAPayer());
        assertEquals(1, controller.listerFactures().size());

        assertThrows(
                IllegalStateException.class,
                () -> controller.creerFacture(
                        new FactureCreateDTO(42L, new BigDecimal("800.00"), LocalDate.of(2026, 12, 4))
                )
        );
    }

    @Test
    void recordsPartialAndFullPaymentsTransactionallyAndRollsBackOverpayment() {
        var repo = new InMemoryFactureRepo();
        var txTracker = new TransactionTracker();
        var txManager = new JdbcTransactionManager(txTracker.connection());
        var service = new FactureServiceImpl(repo, null, null, null, txManager);
        var controller = new FactureController(service);

        Facture facture = controller.creerFacture(
                new FactureCreateDTO(10L, new BigDecimal("600.00"), LocalDate.of(2026, 12, 15))
        );
        assertEquals(1, txTracker.commits.get());
        assertEquals(0, txTracker.rollbacks.get());

        // 1. Premier acompte partiel : 250 MAD -> PARTIELLE, reste 350 MAD
        Facture afterPartial = controller.enregistrerPaiement(new PaiementDTO(facture.getId(), new BigDecimal("250.00")));
        assertEquals(StatutFacture.PARTIELLE, afterPartial.getStatut());
        assertEquals(new BigDecimal("250.00"), afterPartial.getMontantPaye());
        assertEquals(new BigDecimal("350.00"), afterPartial.getResteAPayer());
        assertEquals(2, txTracker.commits.get());

        // 2. Sur-paiement (400 > reste 350) -> rejet + rollback JDBC + état inchangé
        assertThrows(
                IllegalArgumentException.class,
                () -> controller.enregistrerPaiement(new PaiementDTO(facture.getId(), new BigDecimal("400.00")))
        );
        assertEquals(1, txTracker.rollbacks.get());
        assertEquals(new BigDecimal("250.00"), controller.consulterFacture(facture.getId()).getMontantPaye());
        assertEquals(StatutFacture.PARTIELLE, controller.consulterFacture(facture.getId()).getStatut());

        // 3. Règlement du solde : 350 MAD -> PAYEE, reste 0.00 MAD
        Facture afterFull = controller.enregistrerPaiement(new PaiementDTO(facture.getId(), new BigDecimal("350.00")));
        assertEquals(StatutFacture.PAYEE, afterFull.getStatut());
        assertEquals(new BigDecimal("600.00"), afterFull.getMontantPaye());
        assertEquals(new BigDecimal("0.00"), afterFull.getResteAPayer());
        assertEquals(3, txTracker.commits.get());

        // 4. Paiement sur facture déjà soldée -> refusé (IllegalStateException) + rollback
        assertThrows(
                IllegalStateException.class,
                () -> controller.enregistrerPaiement(new PaiementDTO(facture.getId(), new BigDecimal("10.00")))
        );
        assertEquals(2, txTracker.rollbacks.get());
    }

    @Test
    void generatesFactureAutomaticallyFromConsultationLinesAndRejectsCancelledConsultation() {
        var factureRepo = new InMemoryFactureRepo();
        var consultRepo = new InMemoryConsultationRepo();
        var ligneRepo = new InMemoryLigneConsultationRepo();
        var patientRepo = new InMemoryPatientRepo();

        Consultation c1 = new Consultation(1L, 2L);
        c1.setIdConsultation(100L);
        c1.setStatut(StatutConsultation.TERMINEE);
        c1.setDateConsultation(LocalDateTime.of(2026, 12, 16, 10, 30));
        consultRepo.store.put(100L, c1);

        Consultation cCancelled = new Consultation(1L, 2L);
        cCancelled.setIdConsultation(101L);
        cCancelled.setStatut(StatutConsultation.ANNULEE);
        consultRepo.store.put(101L, cCancelled);

        Acte detartrage = new Acte();
        detartrage.setIdActe(3L);
        detartrage.setCode("DETARTRAGE");
        detartrage.setLibelle("Détartrage");

        LigneConsultation l1 = new LigneConsultation(1L, 100L, 3L, 11, new BigDecimal("200.00"), 2, detartrage);
        LigneConsultation l2 = new LigneConsultation(2L, 100L, 4L, 26, new BigDecimal("300.00"), 1, null);
        ligneRepo.byConsultation.put(100L, List.of(l1, l2));

        var service = new FactureServiceImpl(factureRepo, consultRepo, ligneRepo, patientRepo, null);
        var controller = new FactureController(service);

        assertEquals(1, controller.listerConsultationsFacturables().size());
        assertEquals(new BigDecimal("700.00"), controller.calculerMontantConsultation(100L));

        Facture generated = controller.genererFactureDepuisConsultation(100L);
        assertEquals(new BigDecimal("700.00"), generated.getMontantTotal());
        assertEquals(new BigDecimal("0.00"), generated.getMontantPaye());
        assertEquals(StatutFacture.NON_PAYEE, generated.getStatut());
        assertTrue(controller.listerConsultationsFacturables().isEmpty());

        assertThrows(IllegalStateException.class, () -> controller.genererFactureDepuisConsultation(100L));
        assertThrows(IllegalStateException.class, () -> controller.genererFactureDepuisConsultation(101L));
        assertThrows(IllegalArgumentException.class, () -> controller.genererFactureDepuisConsultation(999L));
    }

    @Test
    void computesCaisseSummaryAndFiltersByStatusAndPeriod() {
        var repo = new InMemoryFactureRepo();
        var controller = new FactureController(new FactureServiceImpl(repo));

        Facture f1 = controller.creerFacture(
                new FactureCreateDTO(1L, new BigDecimal("500.00"), LocalDate.of(2026, 12, 1)));
        Facture f2 = controller.creerFacture(
                new FactureCreateDTO(2L, new BigDecimal("400.00"), LocalDate.of(2026, 12, 10)));
        controller.creerFacture(
                new FactureCreateDTO(3L, new BigDecimal("100.00"), LocalDate.of(2026, 12, 16)));

        controller.enregistrerPaiement(new PaiementDTO(f1.getId(), new BigDecimal("500.00")));
        controller.enregistrerPaiement(new PaiementDTO(f2.getId(), new BigDecimal("150.00")));

        assertEquals(1, controller.listerParStatut(StatutFacture.PAYEE).size());
        assertEquals(1, controller.listerParStatut(StatutFacture.PARTIELLE).size());
        assertEquals(1, controller.listerParStatut(StatutFacture.NON_PAYEE).size());
        assertEquals(2, controller.listerImpayees().size());

        CaisseSummaryDTO global = controller.calculerResumeCaisse();
        assertEquals(3, global.nombreFactures());
        assertEquals(1, global.nombrePayees());
        assertEquals(1, global.nombrePartielles());
        assertEquals(1, global.nombreNonPayees());
        assertEquals(new BigDecimal("1000.00"), global.totalFacture());
        assertEquals(new BigDecimal("650.00"), global.totalEncaisse());
        assertEquals(new BigDecimal("350.00"), global.totalResteAPayer());
        assertEquals(new BigDecimal("65.0"), global.getTauxEncaissement());

        CaisseSummaryDTO midDec = controller.calculerResumeCaisse(
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 17));
        assertEquals(2, midDec.nombreFactures());
        assertEquals(new BigDecimal("500.00"), midDec.totalFacture());
        assertEquals(new BigDecimal("150.00"), midDec.totalEncaisse());
        assertEquals(new BigDecimal("350.00"), midDec.totalResteAPayer());

        assertThrows(
                IllegalArgumentException.class,
                () -> controller.listerParPeriode(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10))
        );
    }

    @Test
    void exportsBusinessCompliantPdfInvoiceWithPatientActsAndTotals(@TempDir Path tempDir) throws Exception {
        var factureRepo = new InMemoryFactureRepo();
        var consultRepo = new InMemoryConsultationRepo();
        var ligneRepo = new InMemoryLigneConsultationRepo();
        var patientRepo = new InMemoryPatientRepo();

        Patient patient = Patient.builder()
                .idPatient(7L)
                .nom("Alami")
                .prenom("Youssef")
                .age(29)
                .email("youssef.alami@example.com")
                .tel("0661122334")
                .build();
        patientRepo.store.put(7L, patient);

        Consultation consult = new Consultation(7L, 2L);
        consult.setIdConsultation(77L);
        consult.setStatut(StatutConsultation.TERMINEE);
        consult.setDateConsultation(LocalDateTime.of(2026, 12, 17, 14, 15));
        consultRepo.store.put(77L, consult);

        Acte couronne = new Acte();
        couronne.setIdActe(9L);
        couronne.setCode("COURONNE");
        couronne.setLibelle("Couronne ceramo-metallique");

        ligneRepo.byConsultation.put(77L, List.of(
                new LigneConsultation(1L, 77L, 9L, 14, new BigDecimal("1800.00"), 1, couronne)
        ));

        var controller = new FactureController(
                new FactureServiceImpl(factureRepo, consultRepo, ligneRepo, patientRepo, null));
        Facture facture = controller.genererFactureDepuisConsultation(77L);
        controller.enregistrerPaiement(new PaiementDTO(facture.getId(), new BigDecimal("800.00")));

        FactureDetailsDTO details = controller.consulterDetailsFacture(facture.getId());
        assertNotNull(details.patient());
        assertEquals(1, details.lignes().size());

        Path pdfPath = tempDir.resolve("facture_test.pdf");
        Path exported = controller.exporterFacturePdf(facture.getId(), pdfPath);

        assertTrue(Files.isRegularFile(exported));
        assertTrue(Files.size(exported) > 500, "Generated PDF should be non-empty");

        byte[] headerBytes = Files.readAllBytes(exported);
        assertEquals('%', (char) headerBytes[0]);
        assertEquals('P', (char) headerBytes[1]);
        assertEquals('D', (char) headerBytes[2]);
        assertEquals('F', (char) headerBytes[3]);

        try (PdfReader reader = new PdfReader(exported.toString())) {
            assertEquals(1, reader.getNumberOfPages());
            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertFalse(text.isBlank());
            assertTrue(text.contains("DentalSoft"));
            assertTrue(text.contains("Youssef Alami"));
            assertTrue(text.contains("COURONNE"));
            assertTrue(text.contains("1800.00 MAD"));
            assertTrue(text.contains("800.00 MAD"));
            assertTrue(text.contains("1000.00 MAD"));
            assertTrue(text.contains("PARTIELLE"));
        }
    }

    private static final class TransactionTracker {
        private final AtomicBoolean autoCommit = new AtomicBoolean(true);
        private final AtomicInteger commits = new AtomicInteger();
        private final AtomicInteger rollbacks = new AtomicInteger();

        Connection connection() {
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getAutoCommit" -> autoCommit.get();
                        case "setAutoCommit" -> {
                            autoCommit.set((Boolean) args[0]);
                            yield null;
                        }
                        case "commit" -> {
                            commits.incrementAndGet();
                            yield null;
                        }
                        case "rollback" -> {
                            rollbacks.incrementAndGet();
                            yield null;
                        }
                        default -> null;
                    });
        }
    }

    private static final class InMemoryFactureRepo implements FactureRepo {
        private final Map<Long, Facture> store = new LinkedHashMap<>();
        private long sequence = 1L;

        @Override
        public List<Facture> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Facture findById(Long identity) {
            return store.get(identity);
        }

        @Override
        public Optional<Facture> findByConsultationId(Long idConsultation) {
            return store.values().stream()
                    .filter(f -> idConsultation.equals(f.getIdConsultation()))
                    .findFirst();
        }

        @Override
        public List<Facture> findByStatut(StatutFacture statut) {
            return store.values().stream()
                    .filter(f -> statut == f.getStatut())
                    .toList();
        }

        @Override
        public List<Facture> findImpayees() {
            return store.values().stream()
                    .filter(f -> f.getStatut() == StatutFacture.NON_PAYEE
                            || f.getStatut() == StatutFacture.PARTIELLE)
                    .toList();
        }

        @Override
        public List<Facture> findByDateBetween(LocalDate dateDebut, LocalDate dateFin) {
            return store.values().stream()
                    .filter(f -> f.getDate() != null
                            && !f.getDate().isBefore(dateDebut)
                            && !f.getDate().isAfter(dateFin))
                    .toList();
        }

        @Override
        public Facture save(Facture newElement) {
            newElement.setId(sequence++);
            store.put(newElement.getId(), copy(newElement));
            return copy(newElement);
        }

        @Override
        public boolean update(Facture newValuesElement) {
            if (newValuesElement == null || !store.containsKey(newValuesElement.getId())) {
                return false;
            }
            store.put(newValuesElement.getId(), copy(newValuesElement));
            return true;
        }

        @Override
        public boolean delete(Facture element) {
            return element != null && deleteById(element.getId());
        }

        @Override
        public boolean deleteById(Long identity) {
            return store.remove(identity) != null;
        }

        private static Facture copy(Facture source) {
            return Facture.builder()
                    .id(source.getId())
                    .montantTotal(source.getMontantTotal())
                    .montantPaye(source.getMontantPaye())
                    .date(source.getDate())
                    .statut(source.getStatut())
                    .idConsultation(source.getIdConsultation())
                    .build();
        }
    }

    private static final class InMemoryConsultationRepo implements ConsultationRepo {
        private final Map<Long, Consultation> store = new LinkedHashMap<>();

        @Override
        public List<Consultation> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Consultation findById(Long identity) {
            return store.get(identity);
        }

        @Override
        public Consultation save(Consultation newElement) {
            store.put(newElement.getIdConsultation(), newElement);
            return newElement;
        }

        @Override
        public boolean update(Consultation newValuesElement) {
            store.put(newValuesElement.getIdConsultation(), newValuesElement);
            return true;
        }

        @Override
        public boolean delete(Consultation element) {
            return element != null && deleteById(element.getIdConsultation());
        }

        @Override
        public boolean deleteById(Long identity) {
            return store.remove(identity) != null;
        }

        @Override
        public List<Consultation> findByPatient(Long idPatient) {
            return store.values().stream().filter(c -> idPatient.equals(c.getIdPatient())).toList();
        }

        @Override
        public List<Consultation> findByMedecin(Long idMedecin) {
            return store.values().stream().filter(c -> idMedecin.equals(c.getIdMedecin())).toList();
        }

        @Override
        public List<Consultation> findByStatut(StatutConsultation statut) {
            return store.values().stream().filter(c -> statut == c.getStatut()).toList();
        }

        @Override
        public Consultation findByRdv(Long idRdv) {
            return store.values().stream().filter(c -> idRdv.equals(c.getIdRdv())).findFirst().orElse(null);
        }
    }

    private static final class InMemoryLigneConsultationRepo implements LigneConsultationRepo {
        private final Map<Long, List<LigneConsultation>> byConsultation = new LinkedHashMap<>();

        @Override
        public List<LigneConsultation> findByConsultation(Long idConsultation) {
            return byConsultation.getOrDefault(idConsultation, List.of());
        }

        @Override
        public boolean deleteByConsultation(Long idConsultation) {
            return byConsultation.remove(idConsultation) != null;
        }

        @Override
        public List<LigneConsultation> findAll() {
            return byConsultation.values().stream().flatMap(List::stream).toList();
        }

        @Override
        public LigneConsultation findById(Long identity) {
            return null;
        }

        @Override
        public LigneConsultation save(LigneConsultation newElement) {
            return newElement;
        }

        @Override
        public boolean update(LigneConsultation newValuesElement) {
            return false;
        }

        @Override
        public boolean delete(LigneConsultation element) {
            return false;
        }

        @Override
        public boolean deleteById(Long identity) {
            return false;
        }
    }

    private static final class InMemoryPatientRepo implements PatientRepo {
        private final Map<Long, Patient> store = new LinkedHashMap<>();

        @Override
        public List<Patient> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Patient findById(Long identity) {
            return store.get(identity);
        }

        @Override
        public Patient save(Patient newElement) {
            store.put(newElement.getIdPatient(), newElement);
            return newElement;
        }

        @Override
        public boolean update(Patient newValuesElement) {
            store.put(newValuesElement.getIdPatient(), newValuesElement);
            return true;
        }

        @Override
        public boolean delete(Patient element) {
            return element != null && deleteById(element.getIdPatient());
        }

        @Override
        public boolean deleteById(Long identity) {
            return store.remove(identity) != null;
        }

        @Override
        public List<Patient> findByNomLike(String mc) {
            if (mc == null) {
                return findAll();
            }
            return store.values().stream()
                    .filter(p -> p.getNom() != null && p.getNom().toLowerCase().contains(mc.toLowerCase()))
                    .toList();
        }
    }
}
