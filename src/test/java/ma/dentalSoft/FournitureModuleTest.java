package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.FournitureRepo;
import ma.dentalSoft.service.impl.FournitureServiceImpl;
import org.junit.jupiter.api.Test;

class FournitureModuleTest {

    private static Fourniture fourniture(String nom, int quantite, int seuil) {
        return Fourniture.builder()
                .nom(nom)
                .categorie(CategorieFourniture.CONSOMMABLE)
                .quantiteStock(quantite)
                .seuilAlerte(seuil)
                .fournisseur("DentaPharma")
                .prixUnitaire(new BigDecimal("25.00"))
                .build();
    }

    @Test
    void stockBasWhenQuantiteIsLowerOrEqualToSeuil() {
        assertTrue(fourniture("A", 4, 5).isStockBas());
        assertTrue(fourniture("B", 5, 5).isStockBas());
        assertFalse(fourniture("C", 6, 5).isStockBas());
    }

    @Test
    void rejectsInvalidFournitures() {
        var service = new FournitureServiceImpl(new InMemoryFournitureRepo());

        assertThrows(ServiceException.class, () -> service.save(null));
        assertThrows(ServiceException.class, () -> service.save(fourniture("  ", 1, 1)));
        assertThrows(ServiceException.class, () -> service.save(fourniture("Gants", -1, 1)));
        assertThrows(ServiceException.class, () -> service.save(fourniture("Gants", 1, -1)));

        var sansCategorie = fourniture("Gants", 1, 1);
        sansCategorie.setCategorie(null);
        assertThrows(ServiceException.class, () -> service.save(sansCategorie));

        var prixNegatif = fourniture("Gants", 1, 1);
        prixNegatif.setPrixUnitaire(new BigDecimal("-1"));
        assertThrows(ServiceException.class, () -> service.save(prixNegatif));
    }

    @Test
    void createsUpdatesAndDeletesFourniture() {
        var service = new FournitureServiceImpl(new InMemoryFournitureRepo());

        var saved = service.save(fourniture("  Gants nitrile ", 40, 10));
        assertNotNull(saved.getId());
        assertEquals("Gants nitrile", saved.getNom());

        saved.setQuantiteStock(50);
        assertTrue(service.update(saved));
        assertEquals(50, service.findById(saved.getId()).getQuantiteStock());

        assertTrue(service.deleteById(saved.getId()));
        assertEquals(0, service.findAll().size());
    }

    @Test
    void updateRequiresAnId() {
        var service = new FournitureServiceImpl(new InMemoryFournitureRepo());
        assertThrows(ServiceException.class, () -> service.update(fourniture("Gants", 1, 1)));
    }

    @Test
    void listsOnlyFournituresInStockBas() {
        var service = new FournitureServiceImpl(new InMemoryFournitureRepo());
        service.save(fourniture("Gants", 40, 10));
        service.save(fourniture("Masques", 8, 10));
        service.save(fourniture("Ciment", 4, 4));

        var stockBas = service.findStockBas();

        assertEquals(2, stockBas.size());
        assertTrue(stockBas.stream().noneMatch(f -> f.getNom().equals("Gants")));
    }

    @Test
    void searchesByNameIgnoringCase() {
        var service = new FournitureServiceImpl(new InMemoryFournitureRepo());
        service.save(fourniture("Gants nitrile", 40, 10));
        service.save(fourniture("Masques", 8, 10));

        assertEquals(1, service.findByNomLike("GANTS").size());
        assertEquals(2, service.findByNomLike("").size());
    }

    @Test
    void wrapsRepositoryFailureOnDelete() {
        var repo = new InMemoryFournitureRepo();
        repo.failOnDelete = true;
        var service = new FournitureServiceImpl(repo);

        assertThrows(ServiceException.class, () -> service.deleteById(1L));
    }

    private static final class InMemoryFournitureRepo implements FournitureRepo {
        private final Map<Long, Fourniture> store = new LinkedHashMap<>();
        private long sequence = 1L;
        private boolean failOnDelete;

        @Override
        public List<Fourniture> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Fourniture findById(Long identity) {
            return store.get(identity);
        }

        @Override
        public Fourniture save(Fourniture newElement) {
            newElement.setId(sequence++);
            store.put(newElement.getId(), newElement);
            return newElement;
        }

        @Override
        public boolean update(Fourniture newValuesElement) {
            if (!store.containsKey(newValuesElement.getId())) {
                return false;
            }
            store.put(newValuesElement.getId(), newValuesElement);
            return true;
        }

        @Override
        public boolean delete(Fourniture element) {
            return deleteById(element.getId());
        }

        @Override
        public boolean deleteById(Long identity) {
            if (failOnDelete) {
                throw new RepositoryException("FK violation");
            }
            return store.remove(identity) != null;
        }

        @Override
        public List<Fourniture> findByNomLike(String mc) {
            var needle = mc == null ? "" : mc.trim().toLowerCase();
            return store.values().stream()
                    .filter(f -> f.getNom().toLowerCase().contains(needle))
                    .toList();
        }

        @Override
        public List<Fourniture> findByCategorie(CategorieFourniture categorie) {
            return store.values().stream().filter(f -> f.getCategorie() == categorie).toList();
        }

        @Override
        public List<Fourniture> findStockBas() {
            return store.values().stream().filter(Fourniture::isStockBas).toList();
        }
    }
}