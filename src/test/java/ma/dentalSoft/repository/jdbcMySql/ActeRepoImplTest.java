package ma.dentalSoft.repository.jdbcMySql;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.exceptions.RepositoryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ActeRepoImplTest extends RepositoryTestSupport {

    private ActeRepoImpl repo;

    @BeforeEach
    void init() {
        repo = new ActeRepoImpl(connection);
    }

    @Test
    void saveAssignsIdAndFindByIdRoundTrips() {
        var saved = saveActe(repo, "300.00");
        assertNotNull(saved.getIdActe());

        var found = repo.findById(saved.getIdActe());
        assertNotNull(found);
        assertEquals(saved.getCode(), found.getCode());
        assertEquals(saved.getLibelle(), found.getLibelle());
        assertMoney("300.00", found.getPrixDeBase());
        assertEquals(30, found.getDureeEstimeeMin());
        assertTrue(found.getActif());
    }

    @Test
    void saveDefaultsActifToTrueWhenNull() {
        var acte = new Acte("T" + uniq(), "Sans actif", new BigDecimal("10.00"));
        acte.setActif(null);
        var saved = repo.save(acte);
        assertTrue(repo.findById(saved.getIdActe()).getActif());
    }

    @Test
    void saveNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> repo.save(null));
    }

    @Test
    void duplicateCodeIsRejected() {
        var first = saveActe(repo, "100.00");
        var dup = new Acte(first.getCode(), "Doublon", new BigDecimal("50.00"));
        assertThrows(RepositoryException.class, () -> repo.save(dup));
    }

    @Test
    void negativePriceIsRejected() {
        var acte = new Acte("T" + uniq(), "Prix négatif", new BigDecimal("-1.00"));
        assertThrows(RepositoryException.class, () -> repo.save(acte));
    }

    @Test
    void findByCodeFindsTrimmedCodeAndHandlesMissing() {
        var saved = saveActe(repo, "100.00");
        assertEquals(saved.getIdActe(), repo.findByCode("  " + saved.getCode() + " ").getIdActe());
        assertNull(repo.findByCode("INEXISTANT_" + uniq()));
        assertNull(repo.findByCode(null));
        assertNull(repo.findByCode("   "));
    }

    @Test
    void findByLibelleLikeIsCaseInsensitiveAndPartial() {
        var token = "Zxq" + uniq();
        var acte = new Acte("T" + uniq(), "Pose " + token + " spéciale", new BigDecimal("80.00"));
        var saved = repo.save(acte);

        var result = repo.findByLibelleLike(token.toUpperCase());
        assertEquals(1, result.size());
        assertEquals(saved.getIdActe(), result.get(0).getIdActe());
        assertTrue(repo.findByLibelleLike("introuvable_" + uniq()).isEmpty());
    }

    @Test
    void findActifsExcludesInactiveActes() {
        var actif = saveActe(repo, "10.00");
        var inactif = saveActe(repo, "10.00");
        inactif.setActif(false);
        assertTrue(repo.update(inactif));

        var ids = repo.findActifs().stream().map(Acte::getIdActe).toList();
        assertTrue(ids.contains(actif.getIdActe()));
        assertFalse(ids.contains(inactif.getIdActe()));
    }

    @Test
    void findAllContainsSavedActe() {
        var saved = saveActe(repo, "10.00");
        List<Acte> all = repo.findAll();
        assertTrue(all.stream().anyMatch(a -> a.getIdActe().equals(saved.getIdActe())));
    }

    @Test
    void updateModifiesFields() {
        var saved = saveActe(repo, "100.00");
        saved.setLibelle("Libellé modifié");
        saved.setPrixDeBase(new BigDecimal("125.50"));
        saved.setActif(false);

        assertTrue(repo.update(saved));
        var found = repo.findById(saved.getIdActe());
        assertEquals("Libellé modifié", found.getLibelle());
        assertMoney("125.50", found.getPrixDeBase());
        assertFalse(found.getActif());
    }

    @Test
    void updateReturnsFalseForUnknownOrNullId() {
        var ghost = new Acte("T" + uniq(), "Fantôme", new BigDecimal("1.00"));
        assertFalse(repo.update(ghost));
        ghost.setIdActe(-1L);
        assertFalse(repo.update(ghost));
        assertFalse(repo.update(null));
    }

    @Test
    void deleteByIdAndDeleteRemoveActe() {
        var a = saveActe(repo, "10.00");
        var b = saveActe(repo, "10.00");

        assertTrue(repo.deleteById(a.getIdActe()));
        assertNull(repo.findById(a.getIdActe()));
        assertTrue(repo.delete(b));
        assertNull(repo.findById(b.getIdActe()));
    }

    @Test
    void deleteReturnsFalseForUnknownOrNull() {
        assertFalse(repo.deleteById(-1L));
        assertFalse(repo.deleteById(null));
        assertFalse(repo.delete(null));
    }

    @Test
    void findByIdNullReturnsNull() {
        assertNull(repo.findById(null));
    }
}
