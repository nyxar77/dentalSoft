package ma.dentalSoft.repository.jdbcMySql;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.exceptions.RepositoryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsultationRepoImplTest extends RepositoryTestSupport {

    private ActeRepoImpl acteRepo;
    private LigneConsultationRepoImpl ligneRepo;
    private ConsultationRepoImpl repo;
    private long idPatient;
    private long idMedecin;

    @BeforeEach
    void init() throws Exception {
        acteRepo = new ActeRepoImpl(connection);
        ligneRepo = new LigneConsultationRepoImpl(connection, acteRepo);
        repo = new ConsultationRepoImpl(connection, ligneRepo);
        idPatient = insertPatient();
        idMedecin = insertUser("MEDECIN");
    }

    private boolean containsId(java.util.List<Consultation> list, Long id) {
        return list.stream().anyMatch(c -> c.getIdConsultation().equals(id));
    }

    @Test
    void saveAssignsIdAndRoundTrips() {
        var c = new Consultation(idPatient, idMedecin);
        c.setNoteMedecin("Douleur 36");
        var saved = repo.save(c);
        assertNotNull(saved.getIdConsultation());

        var found = repo.findById(saved.getIdConsultation());
        assertEquals(idPatient, found.getIdPatient());
        assertEquals(idMedecin, found.getIdMedecin());
        assertEquals("Douleur 36", found.getNoteMedecin());
        assertEquals(StatutConsultation.EN_COURS, found.getStatut());
        assertNull(found.getIdRdv());
        assertNotNull(found.getDateConsultation());
        assertTrue(found.getLignes().isEmpty());
    }

    @Test
    void saveWithoutDateAndStatutUsesDefaults() {
        var c = new Consultation();
        c.setIdPatient(idPatient);
        c.setIdMedecin(idMedecin);
        c.setStatut(null);
        var saved = repo.save(c);

        var found = repo.findById(saved.getIdConsultation());
        assertEquals(StatutConsultation.EN_COURS, found.getStatut());
        assertTrue(found.getDateConsultation().isAfter(LocalDateTime.now().minusMinutes(5)));
    }

    @Test
    void saveNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> repo.save(null));
    }

    @Test
    void unknownPatientOrMedecinIsRejected() {
        assertThrows(RepositoryException.class, () -> repo.save(new Consultation(-1L, idMedecin)));
        assertThrows(RepositoryException.class, () -> repo.save(new Consultation(idPatient, -1L)));
    }

    @Test
    void findByIdLoadsLinesWithTheirActe() {
        var acte = saveActe(acteRepo, "300.00");
        var c = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        var l1 = new LigneConsultation(acte.getIdActe(), 16, new BigDecimal("300.00"));
        l1.setIdConsultation(c.getIdConsultation());
        var l2 = new LigneConsultation(acte.getIdActe(), 26, new BigDecimal("250.00"));
        l2.setIdConsultation(c.getIdConsultation());
        ligneRepo.save(l1);
        ligneRepo.save(l2);

        var found = repo.findById(c.getIdConsultation());
        assertEquals(2, found.getLignes().size());
        assertNotNull(found.getLignes().get(0).getActe());
        assertEquals(acte.getCode(), found.getLignes().get(0).getActe().getCode());
    }

    @Test
    void findByIdUnknownOrNullReturnsNull() {
        assertNull(repo.findById(-1L));
        assertNull(repo.findById(null));
    }

    @Test
    void findByPatientReturnsOnlyThatPatient() throws Exception {
        var otherPatient = insertPatient();
        var mine1 = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        var mine2 = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.TERMINEE);
        var other = saveConsultation(repo, otherPatient, idMedecin, StatutConsultation.EN_COURS);

        var result = repo.findByPatient(idPatient);
        assertEquals(2, result.size());
        assertTrue(containsId(result, mine1.getIdConsultation()));
        assertTrue(containsId(result, mine2.getIdConsultation()));
        assertFalse(containsId(result, other.getIdConsultation()));
        assertTrue(repo.findByPatient(null).isEmpty());
    }

    @Test
    void findByMedecinReturnsOnlyThatMedecin() throws Exception {
        var otherMedecin = insertUser("MEDECIN");
        var mine = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        var other = saveConsultation(repo, idPatient, otherMedecin, StatutConsultation.EN_COURS);

        var result = repo.findByMedecin(idMedecin);
        assertEquals(1, result.size());
        assertTrue(containsId(result, mine.getIdConsultation()));
        assertFalse(containsId(result, other.getIdConsultation()));
        assertTrue(repo.findByMedecin(null).isEmpty());
    }

    @Test
    void findByStatutFiltersOnStatus() {
        var enCours = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        var terminee = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.TERMINEE);
        var annulee = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.ANNULEE);

        var resTerminee = repo.findByStatut(StatutConsultation.TERMINEE);
        assertTrue(containsId(resTerminee, terminee.getIdConsultation()));
        assertFalse(containsId(resTerminee, enCours.getIdConsultation()));
        assertFalse(containsId(resTerminee, annulee.getIdConsultation()));
        assertTrue(resTerminee.stream().allMatch(c -> c.getStatut() == StatutConsultation.TERMINEE));

        assertTrue(containsId(repo.findByStatut(StatutConsultation.ANNULEE), annulee.getIdConsultation()));
        assertTrue(containsId(repo.findByStatut(StatutConsultation.EN_COURS), enCours.getIdConsultation()));
        assertTrue(repo.findByStatut(null).isEmpty());
    }

    @Test
    void findByRdvFindsLinkedConsultation() throws Exception {
        var idSecretaire = insertUser("SECRETAIRE");
        var idRdv = insertRdv(idPatient, idMedecin, idSecretaire);
        var c = new Consultation(idPatient, idMedecin);
        c.setIdRdv(idRdv);
        var saved = repo.save(c);

        var found = repo.findByRdv(idRdv);
        assertNotNull(found);
        assertEquals(saved.getIdConsultation(), found.getIdConsultation());
        assertEquals(idRdv, found.getIdRdv());
        assertNull(repo.findByRdv(-1L));
        assertNull(repo.findByRdv(null));
    }

    @Test
    void sameRdvCannotBeUsedTwice() throws Exception {
        var idRdv = insertRdv(idPatient, idMedecin, insertUser("SECRETAIRE"));
        var c1 = new Consultation(idPatient, idMedecin);
        c1.setIdRdv(idRdv);
        repo.save(c1);
        var c2 = new Consultation(idPatient, idMedecin);
        c2.setIdRdv(idRdv);
        assertThrows(RepositoryException.class, () -> repo.save(c2));
    }

    @Test
    void findAllContainsSavedConsultation() {
        var c = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        assertTrue(containsId(repo.findAll(), c.getIdConsultation()));
    }

    @Test
    void updateChangesStatusAndNote() {
        var c = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        c.setStatut(StatutConsultation.TERMINEE);
        c.setNoteMedecin("Soins terminés");
        assertTrue(repo.update(c));

        var found = repo.findById(c.getIdConsultation());
        assertEquals(StatutConsultation.TERMINEE, found.getStatut());
        assertEquals("Soins terminés", found.getNoteMedecin());
    }

    @Test
    void updateReturnsFalseForUnknownOrNullId() {
        var ghost = new Consultation(idPatient, idMedecin);
        assertFalse(repo.update(ghost));
        ghost.setIdConsultation(-1L);
        assertFalse(repo.update(ghost));
        assertFalse(repo.update(null));
    }

    @Test
    void deleteRemovesConsultationAndCascadesToLines() {
        var acte = saveActe(acteRepo, "50.00");
        var c = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        var l = new LigneConsultation(acte.getIdActe(), 11, new BigDecimal("50.00"));
        l.setIdConsultation(c.getIdConsultation());
        ligneRepo.save(l);

        assertTrue(repo.deleteById(c.getIdConsultation()));
        assertNull(repo.findById(c.getIdConsultation()));
        assertTrue(ligneRepo.findByConsultation(c.getIdConsultation()).isEmpty());
    }

    @Test
    void deleteEntityAndUnknownCases() {
        var c = saveConsultation(repo, idPatient, idMedecin, StatutConsultation.EN_COURS);
        assertTrue(repo.delete(c));
        assertFalse(repo.deleteById(c.getIdConsultation()));
        assertFalse(repo.deleteById(null));
        assertFalse(repo.delete(null));
    }
}
