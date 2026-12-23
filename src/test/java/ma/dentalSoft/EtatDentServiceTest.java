package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import ma.dentalSoft.domain.EtatDent;
import ma.dentalSoft.domain.StatutDent;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.EtatDentRepo;
import ma.dentalSoft.service.impl.EtatDentServiceImpl;
import ma.dentalSoft.service.validation.EtatDentValidator;
import org.junit.jupiter.api.Test;

class EtatDentServiceTest {

    private final FakeEtatDentRepo repo = new FakeEtatDentRepo();
    private final EtatDentServiceImpl service = new EtatDentServiceImpl(repo);

    @Test
    void acceptsOnlyValidFdiNumbers() {
        for (int valide : new int[]{11, 18, 21, 28, 31, 38, 41, 48}) {
            assertTrue(EtatDentValidator.isNumeroFdiValide(valide), "devrait être valide : " + valide);
        }
        for (int invalide : new int[]{0, 10, 19, 20, 29, 30, 39, 40, 49, 50, 99, -11}) {
            assertFalse(EtatDentValidator.isNumeroFdiValide(invalide), "devrait être invalide : " + invalide);
        }
        assertFalse(EtatDentValidator.isNumeroFdiValide(null));
    }

    @Test
    void fdiListHasThirtyTwoDistinctValidTeeth() {
        assertEquals(32, EtatDentValidator.NUMEROS_FDI.size());
        assertEquals(32L, EtatDentValidator.NUMEROS_FDI.stream().distinct().count());
        assertTrue(EtatDentValidator.NUMEROS_FDI.stream().allMatch(EtatDentValidator::isNumeroFdiValide));
    }

    @Test
    void odontogrammeAlwaysReturnsThirtyTwoTeethDefaultingToSaine() {
        var odontogramme = service.getOdontogramme(1L);

        assertEquals(32, odontogramme.size());
        assertTrue(odontogramme.stream().allMatch(e -> e.getStatut() == StatutDent.SAINE));
        assertEquals(18, odontogramme.get(0).getNumDent());
    }

    @Test
    void updatedToothAppearsInOdontogramme() {
        service.mettreAJour(1L, 36, StatutDent.CARIEE, "  Carie profonde ");

        var dent36 = service.getOdontogramme(1L).stream()
                .filter(e -> e.getNumDent() == 36).findFirst().orElseThrow();

        assertEquals(StatutDent.CARIEE, dent36.getStatut());
        assertEquals("Carie profonde", dent36.getRemarque());
        assertNotNull(dent36.getId());
        // Un autre dossier n'est pas affecté
        assertTrue(service.getOdontogramme(2L).stream().allMatch(e -> e.getId() == null));
    }

    @Test
    void updatingTwiceReplacesTheStateInsteadOfDuplicating() {
        service.mettreAJour(1L, 11, StatutDent.CARIEE, null);
        service.mettreAJour(1L, 11, StatutDent.TRAITEE, "Plombage");

        assertEquals(1, repo.findByDossier(1L).size());
        assertEquals(StatutDent.TRAITEE, repo.findByDossierAndDent(1L, 11).getStatut());
    }

    @Test
    void rejectsInvalidUpdates() {
        assertThrows(ServiceException.class, () -> service.mettreAJour(null, 11, StatutDent.SAINE, null));
        assertThrows(ServiceException.class, () -> service.mettreAJour(1L, 19, StatutDent.SAINE, null));
        assertThrows(ServiceException.class, () -> service.mettreAJour(1L, null, StatutDent.SAINE, null));
        assertThrows(ServiceException.class, () -> service.mettreAJour(1L, 11, null, null));
        assertThrows(ServiceException.class, () -> service.mettreAJour(1L, 11, StatutDent.SAINE, "x".repeat(501)));
        assertThrows(ServiceException.class, () -> service.getOdontogramme(null));
    }

    private static final class FakeEtatDentRepo implements EtatDentRepo {
        private final TreeMap<String, EtatDent> store = new TreeMap<>();
        private long sequence = 1L;

        private static String key(Long idDm, Integer numDent) {
            return idDm + "-" + numDent;
        }

        @Override
        public List<EtatDent> findByDossier(Long idDm) {
            return new ArrayList<>(store.values().stream().filter(e -> e.getIdDm().equals(idDm)).toList());
        }

        @Override
        public EtatDent findByDossierAndDent(Long idDm, Integer numDent) {
            return store.get(key(idDm, numDent));
        }

        @Override
        public EtatDent saveOrUpdate(EtatDent etat) {
            var existing = store.get(key(etat.getIdDm(), etat.getNumDent()));
            etat.setId(existing != null ? existing.getId() : sequence++);
            store.put(key(etat.getIdDm(), etat.getNumDent()), etat);
            return etat;
        }

        @Override
        public boolean deleteByDossierAndDent(Long idDm, Integer numDent) {
            return store.remove(key(idDm, numDent)) != null;
        }
    }
}