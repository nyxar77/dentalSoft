
package ma.dentalSoft.service.impl;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.repository.api.RDVRepository;
import org.junit.jupiter.api.BeforeEach;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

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

        boolean resultat = service.confirmerRendezVous(
                enregistre.getIdRdv()
        );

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

        boolean resultat = service.annulerRendezVous(
                enregistre.getIdRdv()
        );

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

    /**
     * Faux repository utilisé uniquement pour les tests.
     * Il remplace temporairement l'accès à la base de données.
     */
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
    }
}
