package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ma.dentalSoft.domain.CategorieFourniture;
import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.domain.MouvementStock;
import ma.dentalSoft.domain.TypeMouvement;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.FournitureRepo;
import ma.dentalSoft.repository.api.MouvementStockRepo;
import ma.dentalSoft.service.impl.StockServiceImpl;
import org.junit.jupiter.api.Test;

class StockServiceTest {

    private final FakeFournitureRepo fournitures = new FakeFournitureRepo();
    private final FakeMouvementRepo mouvements = new FakeMouvementRepo(fournitures);
    private final StockServiceImpl service = new StockServiceImpl(fournitures, mouvements);

    private Long gantsId() {
        return fournitures.save(Fourniture.builder()
                .nom("Gants").categorie(CategorieFourniture.CONSOMMABLE)
                .quantiteStock(10).seuilAlerte(3).prixUnitaire(BigDecimal.TEN).build()).getId();
    }

    @Test
    void entreeIncreasesStockAndRecordsMovement() {
        var id = gantsId();

        var mouvement = service.enregistrerEntree(id, 5, "  Livraison  ", 1L);

        assertNotNull(mouvement.getId());
        assertEquals(TypeMouvement.ENTREE, mouvement.getType());
        assertEquals("Livraison", mouvement.getMotif());
        assertEquals(15, fournitures.findById(id).getQuantiteStock());
        assertEquals(1, service.historique(id).size());
    }

    @Test
    void sortieDecreasesStock() {
        var id = gantsId();

        service.enregistrerSortie(id, 4, "Consultation", 1L);

        assertEquals(6, fournitures.findById(id).getQuantiteStock());
    }

    @Test
    void sortieCanEmptyTheStockExactly() {
        var id = gantsId();

        service.enregistrerSortie(id, 10, null, 1L);

        assertEquals(0, fournitures.findById(id).getQuantiteStock());
    }

    @Test
    void sortieBeyondStockIsRefusedAndNothingChanges() {
        var id = gantsId();

        assertThrows(ServiceException.class, () -> service.enregistrerSortie(id, 11, "Trop", 1L));

        assertEquals(10, fournitures.findById(id).getQuantiteStock());
        assertEquals(0, service.historique().size());
    }

    @Test
    void rejectsInvalidInputs() {
        var id = gantsId();

        assertThrows(ServiceException.class, () -> service.enregistrerEntree(id, 0, null, 1L));
        assertThrows(ServiceException.class, () -> service.enregistrerEntree(id, -3, null, 1L));
        assertThrows(ServiceException.class, () -> service.enregistrerEntree(null, 1, null, 1L));
        assertThrows(ServiceException.class, () -> service.enregistrerEntree(id, 1, null, null));
        assertThrows(ServiceException.class, () -> service.enregistrerEntree(999L, 1, null, 1L));
        assertThrows(ServiceException.class, () -> service.enregistrerEntree(id, 1, "x".repeat(256), 1L));
    }

    @Test
    void historiqueIsFilteredByFourniture() {
        var gants = gantsId();
        var masques = fournitures.save(Fourniture.builder()
                .nom("Masques").categorie(CategorieFourniture.CONSOMMABLE)
                .quantiteStock(5).seuilAlerte(1).prixUnitaire(BigDecimal.ONE).build()).getId();

        service.enregistrerEntree(gants, 1, null, 1L);
        service.enregistrerEntree(gants, 2, null, 1L);
        service.enregistrerEntree(masques, 3, null, 1L);

        assertEquals(2, service.historique(gants).size());
        assertEquals(1, service.historique(masques).size());
        assertEquals(3, service.historique().size());
    }

    @Test
    void repositoryFailureIsWrappedInServiceException() {
        var id = gantsId();
        mouvements.fail = true;

        assertThrows(ServiceException.class, () -> service.enregistrerEntree(id, 1, null, 1L));
        assertTrue(service.historique().isEmpty());
    }

    // ---------- faux repositories en mémoire ----------

    private static final class FakeFournitureRepo implements FournitureRepo {
        private final Map<Long, Fourniture> store = new LinkedHashMap<>();
        private long sequence = 1L;

        @Override public List<Fourniture> findAll() { return new ArrayList<>(store.values()); }
        @Override public Fourniture findById(Long identity) { return store.get(identity); }
        @Override public Fourniture save(Fourniture f) { f.setId(sequence++); store.put(f.getId(), f); return f; }
        @Override public boolean update(Fourniture f) { return store.replace(f.getId(), f) != null; }
        @Override public boolean delete(Fourniture f) { return deleteById(f.getId()); }
        @Override public boolean deleteById(Long identity) { return store.remove(identity) != null; }
        @Override public List<Fourniture> findByNomLike(String mc) { return findAll(); }
        @Override public List<Fourniture> findByCategorie(CategorieFourniture c) { return findAll(); }
        @Override public List<Fourniture> findStockBas() { return findAll().stream().filter(Fourniture::isStockBas).toList(); }
    }

    /** Simule la transaction : le stock n'est modifié que si le mouvement est enregistré. */
    private static final class FakeMouvementRepo implements MouvementStockRepo {
        private final List<MouvementStock> store = new ArrayList<>();
        private final FakeFournitureRepo fournitures;
        private boolean fail;

        private FakeMouvementRepo(FakeFournitureRepo fournitures) {
            this.fournitures = fournitures;
        }

        @Override public List<MouvementStock> findAll() { return new ArrayList<>(store); }

        @Override
        public List<MouvementStock> findByFourniture(Long idFourniture) {
            return store.stream().filter(m -> m.getIdFourniture().equals(idFourniture)).toList();
        }

        @Override
        public MouvementStock save(MouvementStock m) {
            m.setId((long) store.size() + 1);
            store.add(m);
            return m;
        }

        @Override
        public MouvementStock enregistrerMouvement(MouvementStock m) {
            if (fail) {
                throw new RepositoryException("Erreur SQL simulée");
            }
            var fourniture = fournitures.findById(m.getIdFourniture());
            var delta = m.getType() == TypeMouvement.ENTREE ? m.getQuantite() : -m.getQuantite();
            if (fourniture.getQuantiteStock() + delta < 0) {
                throw new RepositoryException("Stock insuffisant");
            }
            fourniture.setQuantiteStock(fourniture.getQuantiteStock() + delta);
            return save(m);
        }
    }
}