package ma.dentalSoft.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationDto;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.jdbcMySql.ActeRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.ConsultationRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.LigneConsultationRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.RDVRepoImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Scénarios du workflow consultation (ConsultationService + ConsultationValidator),
 * contre MySQL. Voir {@link ServiceTestSupport} : rien n'est jamais validé en base.
 */
class ConsultationServiceImplTest extends ServiceTestSupport {

    private ActeRepoImpl acteRepo;
    private RDVRepoImpl rdvRepo;
    private ConsultationServiceImpl service;
    private long idPatient;
    private long idMedecin;
    private Acte acte;

    @BeforeEach
    void init() throws Exception {
        acteRepo = new ActeRepoImpl(connection);
        var ligneRepo = new LigneConsultationRepoImpl(connection, acteRepo);
        var consultationRepo = new ConsultationRepoImpl(connection, ligneRepo);
        rdvRepo = new RDVRepoImpl(connection);
        service = new ConsultationServiceImpl(
                consultationRepo, ligneRepo, acteRepo, rdvRepo, serviceConnection());

        idPatient = insertPatient();
        idMedecin = insertUser("MEDECIN");
        acte = saveActe(acteRepo, "150.00");
    }

    // ------------------------------------------------------------------ helpers

    private ConsultationDetailsDto start() {
        return service.startFromRdv(new ConsultationStartRequest(null, idPatient, idMedecin, "Note initiale"));
    }

    private LigneConsultationRequest ligne(Long idActe, Integer numDent, String prix, Integer quantite) {
        return new LigneConsultationRequest(idActe, numDent, prix == null ? null : new BigDecimal(prix), quantite);
    }

    private ConsultationDetailsDto addSimpleLigne(Long idConsultation) {
        return service.addLigne(idConsultation, ligne(acte.getIdActe(), 16, null, 1));
    }

    private void assertRejected(Runnable action, String messageFragment) {
        var ex = assertThrows(ServiceException.class, action::run);
        assertTrue(ex.getMessage().contains(messageFragment), "message inattendu : " + ex.getMessage());
    }

    // ------------------------------------------------------------------ démarrage

    @Test
    void startWithoutRdvCreatesAnEnCoursConsultation() {
        var c = start();

        assertNotNull(c.idConsultation());
        assertEquals(StatutConsultation.EN_COURS, c.statut());
        assertNull(c.idRdv());
        assertEquals(Long.valueOf(idPatient), c.idPatient());
        assertEquals(Long.valueOf(idMedecin), c.idMedecin());
        assertEquals("Note initiale", c.noteMedecin());
        assertNotNull(c.dateConsultation());
        assertTrue(c.lignes().isEmpty());
        assertMoney("0", c.montantTotal());
    }

    @Test
    void startRequiresPatientAndMedecin() {
        assertThrows(ServiceException.class, () -> service.startFromRdv(null));
        assertRejected(() -> service.startFromRdv(
                new ConsultationStartRequest(null, null, idMedecin, null)), "patient");
        assertRejected(() -> service.startFromRdv(
                new ConsultationStartRequest(null, idPatient, null, null)), "médecin");
    }

    @Test
    void startWithUnknownPatientFailsAndRollsBack() {
        int before = rollbacks;

        assertThrows(ServiceException.class, () -> service.startFromRdv(
                new ConsultationStartRequest(null, 999_999_999L, idMedecin, null)));
        assertEquals(before + 1, rollbacks);
    }

    @Test
    void startFromRdvLinksTheRdvAndTerminerClosesIt() throws Exception {
        long idSecretaire = insertUser("SECRETAIRE");
        long idRdv = insertRdv(idPatient, idMedecin, idSecretaire);

        var c = service.startFromRdv(new ConsultationStartRequest(idRdv, idPatient, idMedecin, null));
        assertEquals(Long.valueOf(idRdv), c.idRdv());
        assertEquals(StatutConsultation.EN_COURS, c.statut());
        assertNotEquals(StatutRDV.TERMINE, rdvRepo.findById(idRdv).getStatut());

        var closed = service.terminer(c.idConsultation());
        assertEquals(StatutConsultation.TERMINEE, closed.statut());
        assertEquals(StatutRDV.TERMINE, rdvRepo.findById(idRdv).getStatut());
    }

    @Test
    void sameRdvCannotStartTwoConsultations() throws Exception {
        long idRdv = insertRdv(idPatient, idMedecin, insertUser("SECRETAIRE"));
        service.startFromRdv(new ConsultationStartRequest(idRdv, idPatient, idMedecin, null));

        assertRejected(() -> service.startFromRdv(
                new ConsultationStartRequest(idRdv, idPatient, idMedecin, null)), "existe déjà");
    }

    @Test
    void cannotStartFromAnAlreadyFinishedRdv() throws Exception {
        long idRdv = insertRdv(idPatient, idMedecin, insertUser("SECRETAIRE"));
        rdvRepo.updateStatut(idRdv, StatutRDV.TERMINE);

        assertRejected(() -> service.startFromRdv(
                new ConsultationStartRequest(idRdv, idPatient, idMedecin, null)), "Impossible de démarrer");
    }

    @Test
    void cannotStartFromAnUnknownRdv() {
        assertRejected(() -> service.startFromRdv(
                new ConsultationStartRequest(999_999_999L, idPatient, idMedecin, null)), "introuvable");
    }

    // ------------------------------------------------------------------ addLigne

    @Test
    void addLigneUsesPrixDeBaseWhenNoPriceIsGiven() {
        var c = start();

        var updated = service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 16, null, 2));

        assertEquals(1, updated.lignes().size());
        LigneConsultationDto l = updated.lignes().get(0);
        assertEquals(acte.getIdActe(), l.idActe());
        assertEquals(Integer.valueOf(16), l.numDent());
        assertEquals(Integer.valueOf(2), l.quantite());
        assertMoney("150.00", l.prixPatient());
        assertMoney("300.00", l.montantLigne());
        assertMoney("300.00", updated.montantTotal());
    }

    @Test
    void addLigneKeepsACustomPatientPrice() {
        var c = start();

        var updated = service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), null, "120.00", 1));

        assertMoney("120.00", updated.lignes().get(0).prixPatient());
        assertNull(updated.lignes().get(0).numDent());
        assertMoney("120.00", updated.montantTotal());
    }

    @Test
    void addLigneDefaultsQuantityToOne() {
        var c = start();

        var updated = service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 21, null, null));

        assertEquals(Integer.valueOf(1), updated.lignes().get(0).quantite());
    }

    @Test
    void totalIsTheSumOfPrixPatientTimesQuantite() {
        var c = start();
        var acte2 = saveActe(acteRepo, "200.00");

        service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 11, null, 2));
        var updated = service.addLigne(c.idConsultation(), ligne(acte2.getIdActe(), 48, "180.00", 1));

        assertEquals(2, updated.lignes().size());
        assertMoney("480.00", updated.montantTotal());
    }

    @Test
    void addLigneAcceptsFdiBoundaries() {
        var c = start();

        service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 11, null, 1));
        var updated = service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 48, null, 1));

        assertEquals(2, updated.lignes().size());
    }

    @Test
    void addLigneRejectsNumDentOutsideFdi() {
        var c = start();

        for (int dent : new int[] {0, 10, 49, 99, -1}) {
            assertRejected(() -> service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), dent, null, 1)),
                    "numéro de dent");
        }
        assertTrue(service.findById(c.idConsultation()).lignes().isEmpty());
    }

    @Test
    void addLigneRejectsTeethThatDoNotExistInFdi() {
        for (int numDent : new int[] {19, 20, 29, 30, 39, 40}) {
            org.junit.jupiter.api.Assertions.assertThrows(ma.dentalSoft.exceptions.ServiceException.class,
                    () -> ma.dentalSoft.service.validation.ConsultationValidator.validateNumDent(numDent));
        }
    }

    @Test
    void addLigneRejectsNegativePrice() {
        var c = start();

        assertRejected(() -> service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 16, "-1.00", 1)),
                "positif ou nul");
        assertTrue(service.findById(c.idConsultation()).lignes().isEmpty());
    }

    @Test
    void addLigneAcceptsAZeroPrice() {
        var c = start();

        var updated = service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 16, "0", 1));

        assertMoney("0", updated.montantTotal());
    }

    @Test
    void addLigneRejectsInvalidQuantity() {
        var c = start();

        assertRejected(() -> service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 16, null, 0)),
                "quantité");
    }

    @Test
    void addLigneRejectsMissingOrUnknownActe() {
        var c = start();

        assertThrows(ServiceException.class, () -> service.addLigne(c.idConsultation(), null));
        assertRejected(() -> service.addLigne(c.idConsultation(), ligne(null, 16, null, 1)), "acte");
        assertRejected(() -> service.addLigne(c.idConsultation(), ligne(999_999_999L, 16, null, 1)),
                "introuvable");
    }

    @Test
    void addLigneRejectsAnInactiveActe() {
        var c = start();
        acte.setActif(false);
        assertTrue(acteRepo.update(acte));

        assertRejected(() -> service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 16, null, 1)),
                "n'est plus actif");
        assertTrue(service.findById(c.idConsultation()).lignes().isEmpty());
    }

    @Test
    void addLigneRejectsAnUnknownConsultation() {
        assertRejected(() -> service.addLigne(999_999_999L, ligne(acte.getIdActe(), 16, null, 1)),
                "introuvable");
        assertThrows(ServiceException.class, () -> service.addLigne(null, ligne(acte.getIdActe(), 16, null, 1)));
    }

    // ------------------------------------------------------------------ removeLigne

    @Test
    void removeLigneRemovesOnlyThatLine() {
        var c = start();
        addSimpleLigne(c.idConsultation());
        var withTwo = service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 26, null, 1));
        Long toRemove = withTwo.lignes().get(0).idLigne();
        Long toKeep = withTwo.lignes().get(1).idLigne();

        var updated = service.removeLigne(c.idConsultation(), toRemove);

        assertEquals(1, updated.lignes().size());
        assertEquals(toKeep, updated.lignes().get(0).idLigne());
        assertMoney("150.00", updated.montantTotal());
    }

    @Test
    void removeLigneRejectsALineOfAnotherConsultation() {
        var first = start();
        var second = start();
        Long idLigneOfSecond = addSimpleLigne(second.idConsultation()).lignes().get(0).idLigne();

        assertRejected(() -> service.removeLigne(first.idConsultation(), idLigneOfSecond), "n'appartient pas");
        assertEquals(1, service.findById(second.idConsultation()).lignes().size());
    }

    @Test
    void removeLigneRejectsNullOrUnknownLine() {
        var c = start();

        assertThrows(ServiceException.class, () -> service.removeLigne(c.idConsultation(), null));
        assertThrows(ServiceException.class, () -> service.removeLigne(c.idConsultation(), 999_999_999L));
    }

    // ------------------------------------------------------------------ terminer / annuler

    @Test
    void terminerMovesTheConsultationToTerminee() {
        var c = start();
        addSimpleLigne(c.idConsultation());

        var closed = service.terminer(c.idConsultation());

        assertEquals(StatutConsultation.TERMINEE, closed.statut());
        assertEquals(1, closed.lignes().size());
        assertEquals(StatutConsultation.TERMINEE, service.findById(c.idConsultation()).statut());
        assertTrue(idsOf(service.findByStatut(StatutConsultation.TERMINEE)).contains(c.idConsultation()));
    }

    @Test
    void terminerCommitsOnceThroughTheTransaction() {
        var c = start();
        int before = commits;

        service.terminer(c.idConsultation());

        assertEquals(before + 1, commits);
    }

    @Test
    void annulerMovesTheConsultationToAnnulee() {
        var c = start();

        var cancelled = service.annuler(c.idConsultation());

        assertEquals(StatutConsultation.ANNULEE, cancelled.statut());
        assertEquals(StatutConsultation.ANNULEE, service.findById(c.idConsultation()).statut());
    }

    @Test
    void terminerAndAnnulerRejectAnAlreadyClosedConsultation() {
        var finished = start();
        service.terminer(finished.idConsultation());
        var cancelled = start();
        service.annuler(cancelled.idConsultation());

        assertRejected(() -> service.terminer(finished.idConsultation()), "terminee");
        assertRejected(() -> service.annuler(finished.idConsultation()), "terminee");
        assertRejected(() -> service.terminer(cancelled.idConsultation()), "annulee");
        assertRejected(() -> service.annuler(cancelled.idConsultation()), "annulee");
    }

    @Test
    void terminerRejectsUnknownConsultation() {
        assertThrows(ServiceException.class, () -> service.terminer(null));
        assertThrows(ServiceException.class, () -> service.terminer(999_999_999L));
        assertThrows(ServiceException.class, () -> service.annuler(999_999_999L));
    }

    // ------------------------------------------------------------------ consultation clôturée

    @Test
    void aTermineeConsultationIsReadOnly() {
        var c = start();
        Long idLigne = addSimpleLigne(c.idConsultation()).lignes().get(0).idLigne();
        service.terminer(c.idConsultation());

        assertRejected(() -> addSimpleLigne(c.idConsultation()), "terminee");
        assertRejected(() -> service.removeLigne(c.idConsultation(), idLigne), "terminee");
        assertRejected(() -> service.update(
                new ConsultationUpdateRequest(c.idConsultation(), "Autre note", null)), "terminee");

        var unchanged = service.findById(c.idConsultation());
        assertEquals("Note initiale", unchanged.noteMedecin());
        assertEquals(1, unchanged.lignes().size());
    }

    @Test
    void anAnnuleeConsultationIsReadOnly() {
        var c = start();
        service.annuler(c.idConsultation());

        assertRejected(() -> addSimpleLigne(c.idConsultation()), "annulee");
        assertRejected(() -> service.update(
                new ConsultationUpdateRequest(c.idConsultation(), "Autre note", null)), "annulee");
    }

    // ------------------------------------------------------------------ update

    @Test
    void updateChangesTheNoteAndKeepsTheLinesWhenNoneAreGiven() {
        var c = start();
        addSimpleLigne(c.idConsultation());

        var updated = service.update(new ConsultationUpdateRequest(c.idConsultation(), "Nouvelle note", null));

        assertEquals("Nouvelle note", updated.noteMedecin());
        assertEquals(1, updated.lignes().size());
    }

    @Test
    void updateReplacesTheLinesWhenAListIsGiven() {
        var c = start();
        addSimpleLigne(c.idConsultation());
        var acte2 = saveActe(acteRepo, "200.00");

        var updated = service.update(new ConsultationUpdateRequest(
                c.idConsultation(), null, List.of(ligne(acte2.getIdActe(), 36, null, 3))));

        assertEquals("Note initiale", updated.noteMedecin());
        assertEquals(1, updated.lignes().size());
        assertEquals(acte2.getIdActe(), updated.lignes().get(0).idActe());
        assertMoney("600.00", updated.montantTotal());
    }

    @Test
    void updateRequiresAnId() {
        assertThrows(ServiceException.class, () -> service.update(null));
        assertThrows(ServiceException.class, () -> service.update(
                new ConsultationUpdateRequest(null, "Note", null)));
    }

    // ------------------------------------------------------------------ rollback

    @Test
    void aFailedUpdateRollsBackTheNoteAndTheLines() {
        var c = start();
        addSimpleLigne(c.idConsultation());
        var acte2 = saveActe(acteRepo, "200.00");
        int before = rollbacks;

        // 2e ligne invalide (acte inconnu) : tout doit être annulé, y compris
        // la suppression des anciennes lignes et la 1re nouvelle ligne.
        assertRejected(() -> service.update(new ConsultationUpdateRequest(
                c.idConsultation(), "Note qui ne doit pas rester",
                List.of(ligne(acte2.getIdActe(), 12, null, 1), ligne(999_999_999L, 13, null, 1)))),
                "introuvable");

        assertEquals(before + 1, rollbacks);
        var after = service.findById(c.idConsultation());
        assertEquals("Note initiale", after.noteMedecin());
        assertEquals(1, after.lignes().size());
        assertEquals(acte.getIdActe(), after.lignes().get(0).idActe());
        assertEquals(StatutConsultation.EN_COURS, after.statut());
    }

    @Test
    void aFailedAddLigneRollsBackAndLeavesTheConsultationUntouched() {
        var c = start();
        int before = rollbacks;
        acte.setActif(false);
        assertTrue(acteRepo.update(acte));

        assertThrows(ServiceException.class,
                () -> service.addLigne(c.idConsultation(), ligne(acte.getIdActe(), 16, null, 1)));

        assertEquals(before + 1, rollbacks);
        assertTrue(service.findById(c.idConsultation()).lignes().isEmpty());
    }

    // ------------------------------------------------------------------ recherches

    @Test
    void findByPatientMedecinAndStatutReturnTheConsultation() {
        var c = start();

        assertTrue(idsOf(service.findByPatient(idPatient)).contains(c.idConsultation()));
        assertTrue(idsOf(service.findByMedecin(idMedecin)).contains(c.idConsultation()));
        assertTrue(idsOf(service.findByStatut(StatutConsultation.EN_COURS)).contains(c.idConsultation()));
        assertFalse(idsOf(service.findByStatut(StatutConsultation.ANNULEE)).contains(c.idConsultation()));
    }

    @Test
    void searchesRejectMissingArguments() {
        assertThrows(ServiceException.class, () -> service.findByPatient(null));
        assertThrows(ServiceException.class, () -> service.findByMedecin(null));
        assertThrows(ServiceException.class, () -> service.findByStatut(null));
        assertThrows(ServiceException.class, () -> service.findById(null));
        assertRejected(() -> service.findById(999_999_999L), "introuvable");
    }

    private List<Long> idsOf(List<ConsultationSummaryDto> list) {
        return list.stream().map(ConsultationSummaryDto::idConsultation).toList();
    }
}
