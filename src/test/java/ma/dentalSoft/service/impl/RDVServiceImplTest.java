
package ma.dentalSoft.service.impl;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.repository.api.RDVRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class RDVServiceImplTest {

    private RDVServiceImpl service;
    private FakeRDVRepository repository;

    @BeforeEach
    void setUp() {
        repository = new FakeRDVRepository();
        service = new RDVServiceImpl(repository);
    }

    private RDV creerRdvValide() {
        return RDV.builder()
                .date(LocalDate.now().plusDays(1))
                .heure(LocalTime.of(10, 0))
                .motif("Consultation")
                .statut(StatutRDV.PLANIFIE)
                .idSecretaire(1L)
                .idMedecin(2L)
                .idDm(3L)
                .build();
    }

    private RDV creerRdv(
            LocalDate date,
            LocalTime heure,
            Long idMedecin,
            StatutRDV statut
    ) {
        RDV rdv = creerRdvValide();
        rdv.setDate(date);
        rdv.setHeure(heure);
        rdv.setIdMedecin(idMedecin);
        rdv.setStatut(statut);
        return rdv;
    }

    private void preparerRendezVousAgenda() {
        LocalDate demain = LocalDate.now().plusDays(1);
        LocalDate apresDemain = LocalDate.now().plusDays(2);

        repository.save(creerRdv(
                demain, LocalTime.of(11, 0),
                2L, StatutRDV.PLANIFIE
        ));

        repository.save(creerRdv(
                demain, LocalTime.of(9, 0),
                2L, StatutRDV.CONFIRME
        ));

        repository.save(creerRdv(
                demain, LocalTime.of(10, 0),
                3L, StatutRDV.ANNULE
        ));

        repository.save(creerRdv(
                apresDemain, LocalTime.of(14, 0),
                2L, StatutRDV.TERMINE
        ));
    }

    // ==========================================
    // TESTS GESTION DES RENDEZ-VOUS
    // ==========================================

    @Test
    void creerRendezVousAvecDonneesValides() {
        RDV rdv = creerRdvValide();

        RDV resultat = service.creerRendezVous(rdv);

        assertNotNull(resultat);
        assertEquals(StatutRDV.PLANIFIE, resultat.getStatut());
        assertEquals(1L, resultat.getIdRdv());
        assertEquals(1, repository.rendezVous.size());
    }

    @Test
    void creerRendezVousSansDateDoitLeverUneException() {
        RDV rdv = creerRdvValide();
        rdv.setDate(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.creerRendezVous(rdv)
        );
    }

    @Test
    void confirmerRendezVousPlanifie() {
        RDV rdv = creerRdvValide();
        RDV enregistre = repository.save(rdv);

        boolean resultat =
                service.confirmerRendezVous(enregistre.getIdRdv());

        assertTrue(resultat);
        assertEquals(
                StatutRDV.CONFIRME,
                repository.findById(enregistre.getIdRdv()).getStatut()
        );
    }

    @Test
    void annulerRendezVousPlanifie() {
        RDV rdv = creerRdvValide();
        RDV enregistre = repository.save(rdv);

        boolean resultat =
                service.annulerRendezVous(enregistre.getIdRdv());

        assertTrue(resultat);
        assertEquals(
                StatutRDV.ANNULE,
                repository.findById(enregistre.getIdRdv()).getStatut()
        );
    }

    @Test
    void confirmerRendezVousInexistantRetourneFalse() {
        assertFalse(service.confirmerRendezVous(999L));
    }

    @Test
    void creerRendezVousSurCreneauOccupeDoitLeverUneException() {
        RDV rendezVousExistant = creerRdvValide();
        repository.save(rendezVousExistant);

        assertThrows(
                IllegalStateException.class,
                () -> service.creerRendezVous(creerRdvValide())
        );

        assertEquals(1, repository.rendezVous.size());
    }

    @Test
    void modifierRendezVousSansChangerCreneauDoitReussir() {
        RDV rdv = creerRdvValide();
        RDV enregistre = repository.save(rdv);

        enregistre.setMotif("Consultation de contrôle");

        boolean resultat = service.modifierRendezVous(enregistre);

        assertTrue(resultat);
        assertEquals(
                "Consultation de contrôle",
                repository.findById(enregistre.getIdRdv()).getMotif()
        );
        assertEquals(1, repository.rendezVous.size());
    }

    @Test
    void modifierRendezVousSurCreneauOccupeDoitLeverUneException() {
        RDV premierRdv = creerRdvValide();
        RDV premierEnregistre = repository.save(premierRdv);

        RDV deuxiemeRdv = creerRdvValide();
        deuxiemeRdv.setHeure(LocalTime.of(11, 0));

        RDV deuxiemeEnregistre = repository.save(deuxiemeRdv);

        deuxiemeEnregistre.setHeure(premierEnregistre.getHeure());

        assertThrows(
                IllegalStateException.class,
                () -> service.modifierRendezVous(deuxiemeEnregistre)
        );

        assertEquals(2, repository.rendezVous.size());
    }

    // ==========================================
    // TESTS AGENDA
    // ==========================================

    @Test
    void findByDateRetourneLesRendezVousDeLaDate() {
        preparerRendezVousAgenda();

        LocalDate demain = LocalDate.now().plusDays(1);

        List<RDV> resultat = service.findByDate(demain);

        assertEquals(3, resultat.size());
        assertTrue(resultat.stream()
                .allMatch(rdv -> rdv.getDate().equals(demain)));
    }

    @Test
    void findByDateTrieLesRendezVousParHeure() {
        preparerRendezVousAgenda();

        List<RDV> resultat =
                service.findByDate(LocalDate.now().plusDays(1));

        assertEquals(
                LocalTime.of(9, 0),
                resultat.get(0).getHeure()
        );

        assertEquals(
                LocalTime.of(10, 0),
                resultat.get(1).getHeure()
        );

        assertEquals(
                LocalTime.of(11, 0),
                resultat.get(2).getHeure()
        );
    }

    @Test
    void findByDateAvecDateNullDoitLeverUneException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.findByDate(null)
        );
    }

    @Test
    void findByPeriodRetourneLesRendezVousDeLaPeriode() {
        preparerRendezVousAgenda();

        LocalDate demain = LocalDate.now().plusDays(1);
        LocalDate apresDemain = LocalDate.now().plusDays(2);

        List<RDV> resultat =
                service.findByPeriod(demain, apresDemain);

        assertEquals(4, resultat.size());
    }

    @Test
    void findByPeriodTrieChronologiquement() {
        preparerRendezVousAgenda();

        LocalDate demain = LocalDate.now().plusDays(1);
        LocalDate apresDemain = LocalDate.now().plusDays(2);

        List<RDV> resultat =
                service.findByPeriod(demain, apresDemain);

        for (int i = 0; i < resultat.size() - 1; i++) {
            RDV actuel = resultat.get(i);
            RDV suivant = resultat.get(i + 1);

            boolean ordreCorrect =
                    actuel.getDate().isBefore(suivant.getDate())
                            || (actuel.getDate().isEqual(suivant.getDate())
                            && !actuel.getHeure().isAfter(suivant.getHeure()));

            assertTrue(ordreCorrect);
        }
    }

    @Test
    void findByPeriodAvecDatesNullesDoitLeverUneException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.findByPeriod(null, LocalDate.now())
        );
    }

    @Test
    void findByPeriodAvecDatesInverseesDoitLeverUneException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.findByPeriod(
                        LocalDate.now().plusDays(3),
                        LocalDate.now().plusDays(1)
                )
        );
    }

    @Test
    void findByMedecinRetourneLesRendezVousDuMedecin() {
        preparerRendezVousAgenda();

        List<RDV> resultat = service.findByMedecin(2L);

        assertEquals(3, resultat.size());

        assertTrue(resultat.stream()
                .allMatch(rdv -> rdv.getIdMedecin().equals(2L)));
    }

    @Test
    void findByMedecinAvecIdInvalideDoitLeverUneException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.findByMedecin(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.findByMedecin(0L)
        );
    }

    @Test
    void findByStatutRetourneLesRendezVousDuStatut() {
        preparerRendezVousAgenda();

        List<RDV> resultat =
                service.findByStatut(StatutRDV.ANNULE);

        assertEquals(1, resultat.size());

        assertEquals(
                StatutRDV.ANNULE,
                resultat.get(0).getStatut()
        );
    }

    @Test
    void findByStatutNullDoitLeverUneException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.findByStatut(null)
        );
    }

    // ==========================================
    // FAKE REPOSITORY
    // ==========================================

    private static class FakeRDVRepository implements RDVRepository {

        private final List<RDV> rendezVous = new ArrayList<>();
        private long prochainId = 1;

        @Override
        public List<RDV> findAll() {
            return new ArrayList<>(rendezVous);
        }

        @Override
        public RDV findById(Long id) {
            return rendezVous.stream()
                    .filter(rdv -> rdv.getIdRdv().equals(id))
                    .findFirst()
                    .orElse(null);
        }

        @Override
        public RDV save(RDV rdv) {
            rdv.setIdRdv(prochainId++);
            rendezVous.add(rdv);
            return rdv;
        }

        @Override
        public boolean update(RDV rdv) {
            for (int i = 0; i < rendezVous.size(); i++) {
                if (rendezVous.get(i).getIdRdv().equals(rdv.getIdRdv())) {
                    rendezVous.set(i, rdv);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean delete(RDV rdv) {
            return rendezVous.removeIf(
                    element -> element.getIdRdv().equals(rdv.getIdRdv())
            );
        }

        @Override
        public boolean deleteById(Long id) {
            return rendezVous.removeIf(
                    rdv -> rdv.getIdRdv().equals(id)
            );
        }

        @Override
        public boolean updateStatut(Long idRdv, StatutRDV nouveauStatut) {
            RDV rdv = findById(idRdv);

            if (rdv == null) {
                return false;
            }

            rdv.setStatut(nouveauStatut);
            return true;
        }

        @Override
        public boolean existeRendezVousPourMedecin(
                Long idMedecin,
                LocalDate date,
                LocalTime heure
        ) {
            return rendezVous.stream().anyMatch(rdv ->
                    rdv.getIdMedecin().equals(idMedecin)
                            && rdv.getDate().equals(date)
                            && rdv.getHeure().equals(heure)
                            && rdv.getStatut() != StatutRDV.ANNULE
            );
        }

        @Override
        public boolean existeAutreRendezVousPourMedecin(
                Long idMedecin,
                LocalDate date,
                LocalTime heure,
                Long idRdvExclu
        ) {
            return rendezVous.stream().anyMatch(rdv ->
                    rdv.getIdMedecin().equals(idMedecin)
                            && rdv.getDate().equals(date)
                            && rdv.getHeure().equals(heure)
                            && !rdv.getIdRdv().equals(idRdvExclu)
                            && rdv.getStatut() != StatutRDV.ANNULE
            );
        }

        @Override
        public List<RDV> findByDate(LocalDate date) {
            return rendezVous.stream()
                    .filter(rdv -> rdv.getDate().equals(date))
                    .collect(Collectors.toList());
        }

        @Override
        public List<RDV> findByPeriod(
                LocalDate dateDebut,
                LocalDate dateFin
        ) {
            return rendezVous.stream()
                    .filter(rdv ->
                            !rdv.getDate().isBefore(dateDebut)
                                    && !rdv.getDate().isAfter(dateFin)
                    )
                    .collect(Collectors.toList());
        }

        @Override
        public List<RDV> findByMedecin(Long idMedecin) {
            return rendezVous.stream()
                    .filter(rdv ->
                            rdv.getIdMedecin().equals(idMedecin)
                    )
                    .collect(Collectors.toList());
        }

        @Override
        public List<RDV> findByStatut(StatutRDV statut) {
            return rendezVous.stream()
                    .filter(rdv -> rdv.getStatut() == statut)
                    .collect(Collectors.toList());
        }
    }
}
