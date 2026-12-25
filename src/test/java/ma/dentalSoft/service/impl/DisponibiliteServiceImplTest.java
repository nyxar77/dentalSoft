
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

import static org.junit.jupiter.api.Assertions.*;

class DisponibiliteServiceImplTest {

    private DisponibiliteServiceImpl service;
    private FakeRDVRepository repository;

    @BeforeEach
    void setUp() {
        repository = new FakeRDVRepository();
        service = new DisponibiliteServiceImpl(repository);
    }

    @Test
    void verifierDisponibiliteCreneauLibreRetourneTrue() {
        boolean resultat = service.verifierDisponibilite(
                2L,
                LocalDate.now().plusDays(1),
                LocalTime.of(10, 0)
        );

        assertTrue(resultat);
    }

    @Test
    void verifierDisponibiliteCreneauOccupeRetourneFalse() {
        repository.creneauOccupe = true;

        boolean resultat = service.verifierDisponibilite(
                2L,
                LocalDate.now().plusDays(1),
                LocalTime.of(10, 0)
        );

        assertFalse(resultat);
    }

    @Test
    void verifierDisponibiliteRendezVousAnnuleNeBloquePasLeCreneau() {
        repository.creneauOccupe = true;
        repository.rendezVousAnnule = true;

        boolean resultat = service.verifierDisponibilite(
                2L,
                LocalDate.now().plusDays(1),
                LocalTime.of(10, 0)
        );

        assertTrue(resultat);
    }

    @Test
    void verifierDisponibiliteDatePasseeRetourneFalse() {
        boolean resultat = service.verifierDisponibilite(
                2L,
                LocalDate.now().minusDays(1),
                LocalTime.of(10, 0)
        );

        assertFalse(resultat);
        assertFalse(repository.verificationEffectuee);
    }

    @Test
    void verifierDisponibiliteAvecIdMedecinNullDoitLeverException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.verifierDisponibilite(
                        null,
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 0)
                )
        );
    }

    @Test
    void verifierDisponibiliteAvecIdMedecinInvalideDoitLeverException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.verifierDisponibilite(
                        0L,
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 0)
                )
        );
    }

    @Test
    void verifierDisponibiliteSansDateDoitLeverException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.verifierDisponibilite(
                        2L,
                        null,
                        LocalTime.of(10, 0)
                )
        );
    }

    @Test
    void verifierDisponibiliteSansHeureDoitLeverException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.verifierDisponibilite(
                        2L,
                        LocalDate.now().plusDays(1),
                        null
                )
        );
    }

    private static class FakeRDVRepository implements RDVRepository {

        private final List<RDV> rendezVous = new ArrayList<>();

        private boolean creneauOccupe;
        private boolean rendezVousAnnule;
        private boolean verificationEffectuee;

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
            rendezVous.add(rdv);
            return rdv;
        }

        @Override
        public boolean update(RDV rdv) {
            return false;
        }

        @Override
        public boolean delete(RDV rdv) {
            return rendezVous.remove(rdv);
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
            verificationEffectuee = true;
            return creneauOccupe && !rendezVousAnnule;
        }

        @Override
        public boolean existeAutreRendezVousPourMedecin(
                Long idMedecin,
                LocalDate date,
                LocalTime heure,
                Long idRdvExclu
        ) {
            return creneauOccupe && !rendezVousAnnule;
        }

        // Méthodes ajoutées pour respecter RDVRepository

        @Override
        public List<RDV> findByDate(LocalDate date) {
            return new ArrayList<>();
        }

        @Override
        public List<RDV> findByPeriod(
                LocalDate dateDebut,
                LocalDate dateFin
        ) {
            return new ArrayList<>();
        }

        @Override
        public List<RDV> findByMedecin(Long idMedecin) {
            return new ArrayList<>();
        }

        @Override
        public List<RDV> findByStatut(StatutRDV statut) {
            return new ArrayList<>();
        }
    }
}
