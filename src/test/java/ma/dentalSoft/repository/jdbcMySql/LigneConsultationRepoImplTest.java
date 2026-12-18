package ma.dentalSoft.repository.jdbcMySql;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.exceptions.RepositoryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LigneConsultationRepoImplTest extends RepositoryTestSupport {

    private ActeRepoImpl acteRepo;
    private LigneConsultationRepoImpl repo;
    private ConsultationRepoImpl consultationRepo;
    private long idPatient;
    private long idMedecin;

    @BeforeEach
    void init() throws Exception {
        acteRepo = new ActeRepoImpl(connection);
        repo = new LigneConsultationRepoImpl(connection, acteRepo);
        consultationRepo = new ConsultationRepoImpl(connection, repo);
        idPatient = insertPatient();
        idMedecin = insertUser("MEDECIN");
    }

    private long newConsultation() {
        return saveConsultation(consultationRepo, idPatient, idMedecin, StatutConsultation.EN_COURS)
                .getIdConsultation();
    }

    private LigneConsultation ligne(long idConsultation, Acte acte, Integer dent, String prix, Integer qte) {
        var l = new LigneConsultation(acte.getIdActe(), dent, new BigDecimal(prix));
        l.setIdConsultation(idConsultation);
        l.setQuantite(qte);
        return l;
    }

    @Test
    void saveAssignsIdAndFindByIdLoadsActe() {
        var acte = saveActe(acteRepo, "300.00");
        var idC = newConsultation();

        var saved = repo.save(ligne(idC, acte, 16, "280.00", 2));
        assertNotNull(saved.getIdLigne());

        var found = repo.findById(saved.getIdLigne());
        assertEquals(idC, found.getIdConsultation());
        assertEquals(acte.getIdActe(), found.getIdActe());
        assertEquals(16, found.getNumDent());
        assertEquals(2, found.getQuantite());
        assertMoney("280.00", found.getPrixPatient());
        assertNotNull(found.getActe());
        assertEquals(acte.getCode(), found.getActe().getCode());
    }

    @Test
    void numDentCanBeNull() {
        var acte = saveActe(acteRepo, "150.00");
        var saved = repo.save(ligne(newConsultation(), acte, null, "150.00", 1));
        assertNull(repo.findById(saved.getIdLigne()).getNumDent());
    }

    @Test
    void missingOrInvalidQuantiteDefaultsToOne() {
        var acte = saveActe(acteRepo, "50.00");
        var idC = newConsultation();
        var a = repo.save(ligne(idC, acte, null, "50.00", null));
        var b = repo.save(ligne(idC, acte, null, "50.00", 0));
        assertEquals(1, repo.findById(a.getIdLigne()).getQuantite());
        assertEquals(1, repo.findById(b.getIdLigne()).getQuantite());
    }

    @Test
    void saveNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> repo.save(null));
    }

    @Test
    void numDentOutsideFdiRangeIsRejected() {
        var acte = saveActe(acteRepo, "50.00");
        var idC = newConsultation();
        assertThrows(RepositoryException.class, () -> repo.save(ligne(idC, acte, 10, "50.00", 1)));
        assertThrows(RepositoryException.class, () -> repo.save(ligne(idC, acte, 49, "50.00", 1)));
    }

    @Test
    void negativePriceIsRejected() {
        var acte = saveActe(acteRepo, "50.00");
        var idC = newConsultation();
        assertThrows(RepositoryException.class, () -> repo.save(ligne(idC, acte, 11, "-5.00", 1)));
    }

    @Test
    void unknownConsultationOrActeIsRejected() {
        var acte = saveActe(acteRepo, "50.00");
        assertThrows(RepositoryException.class, () -> repo.save(ligne(-1L, acte, 11, "50.00", 1)));
        var l = new LigneConsultation(-1L, 11, new BigDecimal("50.00"));
        l.setIdConsultation(newConsultation());
        assertThrows(RepositoryException.class, () -> repo.save(l));
    }

    @Test
    void findByConsultationReturnsOnlyItsLinesInOrder() {
        var acte = saveActe(acteRepo, "50.00");
        var c1 = newConsultation();
        var c2 = newConsultation();
        var l1 = repo.save(ligne(c1, acte, 11, "50.00", 1));
        var l2 = repo.save(ligne(c1, acte, 12, "60.00", 1));
        repo.save(ligne(c2, acte, 13, "70.00", 1));

        var lignes = repo.findByConsultation(c1);
        assertEquals(2, lignes.size());
        assertEquals(l1.getIdLigne(), lignes.get(0).getIdLigne());
        assertEquals(l2.getIdLigne(), lignes.get(1).getIdLigne());
        assertTrue(repo.findByConsultation(null).isEmpty());
    }

    @Test
    void findAllContainsSavedLine() {
        var acte = saveActe(acteRepo, "50.00");
        var saved = repo.save(ligne(newConsultation(), acte, 11, "50.00", 1));
        assertTrue(repo.findAll().stream().anyMatch(l -> l.getIdLigne().equals(saved.getIdLigne())));
    }

    @Test
    void updateModifiesLine() {
        var acte = saveActe(acteRepo, "50.00");
        var autre = saveActe(acteRepo, "90.00");
        var saved = repo.save(ligne(newConsultation(), acte, 11, "50.00", 1));

        saved.setIdActe(autre.getIdActe());
        saved.setNumDent(21);
        saved.setPrixPatient(new BigDecimal("85.00"));
        saved.setQuantite(3);
        assertTrue(repo.update(saved));

        var found = repo.findById(saved.getIdLigne());
        assertEquals(autre.getIdActe(), found.getIdActe());
        assertEquals(21, found.getNumDent());
        assertEquals(3, found.getQuantite());
        assertMoney("85.00", found.getPrixPatient());
    }

    @Test
    void updateReturnsFalseForUnknownOrNullId() {
        var l = new LigneConsultation();
        assertFalse(repo.update(l));
        l.setIdLigne(-1L);
        l.setIdActe(1L);
        l.setPrixPatient(BigDecimal.ONE);
        assertFalse(repo.update(l));
        assertFalse(repo.update(null));
    }

    @Test
    void deleteByIdRemovesLine() {
        var acte = saveActe(acteRepo, "50.00");
        var saved = repo.save(ligne(newConsultation(), acte, 11, "50.00", 1));
        assertTrue(repo.deleteById(saved.getIdLigne()));
        assertNull(repo.findById(saved.getIdLigne()));
        assertFalse(repo.deleteById(saved.getIdLigne()));
        assertFalse(repo.deleteById(null));
        assertFalse(repo.delete(null));
    }

    @Test
    void deleteByConsultationRemovesAllItsLinesOnly() {
        var acte = saveActe(acteRepo, "50.00");
        var c1 = newConsultation();
        var c2 = newConsultation();
        repo.save(ligne(c1, acte, 11, "50.00", 1));
        repo.save(ligne(c1, acte, 12, "50.00", 1));
        repo.save(ligne(c2, acte, 13, "50.00", 1));

        assertTrue(repo.deleteByConsultation(c1));
        assertTrue(repo.findByConsultation(c1).isEmpty());
        assertEquals(1, repo.findByConsultation(c2).size());
        assertFalse(repo.deleteByConsultation(null));
    }

    @Test
    void acteUsedByALineCannotBeDeleted() {
        var acte = saveActe(acteRepo, "50.00");
        repo.save(ligne(newConsultation(), acte, 11, "50.00", 1));
        assertThrows(RepositoryException.class, () -> acteRepo.deleteById(acte.getIdActe()));
    }
}
