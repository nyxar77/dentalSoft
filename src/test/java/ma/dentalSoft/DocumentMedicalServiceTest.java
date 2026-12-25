package ma.dentalSoft;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ma.dentalSoft.domain.DocumentMedical;
import ma.dentalSoft.domain.TypeDocument;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.DocumentMedicalRepo;
import ma.dentalSoft.service.impl.DocumentMedicalServiceImpl;
import ma.dentalSoft.service.validation.DocumentMedicalValidator;
import org.junit.jupiter.api.Test;

class DocumentMedicalServiceTest {

    private final FakeDocumentRepo repo = new FakeDocumentRepo();
    private final Path stockage = creerDossierTemporaire();
    private final DocumentMedicalServiceImpl service = new DocumentMedicalServiceImpl(repo, stockage);

    private static Path creerDossierTemporaire() {
        try {
            return Files.createTempDirectory("dentalsoft-docs");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Path fichierSource(String nom) {
        try {
            var fichier = Files.createTempDirectory("dentalsoft-src").resolve(nom);
            Files.write(fichier, new byte[]{1, 2, 3});
            return fichier;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void importCopiesTheFileAndSavesTheDocument() {
        var document = service.importer(1L, "  Radio avant soin ", TypeDocument.RADIO_PANORAMIQUE,
                "Panoramique", fichierSource("radio patient.png"));

        assertNotNull(document.getId());
        assertEquals("Radio avant soin", document.getTitre());
        assertTrue(document.getCheminFichier().startsWith("1/"));
        assertTrue(Files.exists(service.getFichier(document)));
    }

    @Test
    void importRejectsInvalidInputs() {
        var png = fichierSource("radio.png");

        assertThrows(ServiceException.class, () -> service.importer(null, "T", TypeDocument.BILAN, null, png));
        assertThrows(ServiceException.class, () -> service.importer(1L, " ", TypeDocument.BILAN, null, png));
        assertThrows(ServiceException.class, () -> service.importer(1L, "T", null, null, png));
        assertThrows(ServiceException.class, () -> service.importer(1L, "T", TypeDocument.BILAN, null, null));
        assertThrows(ServiceException.class, () -> service.importer(1L, "T", TypeDocument.BILAN, null,
                stockage.resolve("inexistant.png")));
        assertThrows(ServiceException.class, () -> service.importer(1L, "T", TypeDocument.BILAN, null,
                fichierSource("virus.exe")));
        assertEquals(0, repo.findAll().size());
    }

    @Test
    void failedSaveLeavesNoOrphanFile() throws IOException {
        repo.failOnSave = true;

        assertThrows(ServiceException.class, () -> service.importer(
                1L, "T", TypeDocument.BILAN, null, fichierSource("bilan.pdf")));

        try (var fichiers = Files.walk(stockage)) {
            assertEquals(0L, fichiers.filter(Files::isRegularFile).count());
        }
    }

    @Test
    void deleteRemovesRecordAndFile() {
        var document = service.importer(1L, "Radio", TypeDocument.RADIO_RETRO, null, fichierSource("r.jpg"));
        var fichier = service.getFichier(document);

        assertTrue(service.supprimer(document.getId()));

        assertFalse(Files.exists(fichier));
        assertEquals(0, service.findByDossier(1L).size());
        assertFalse(service.supprimer(document.getId()));
    }

    @Test
    void searchFiltersByKeywordAndType() {
        service.importer(1L, "Radio panoramique", TypeDocument.RADIO_PANORAMIQUE, "Avant extraction", fichierSource("a.png"));
        service.importer(1L, "Bilan sanguin", TypeDocument.BILAN, null, fichierSource("b.pdf"));
        service.importer(2L, "Radio autre patient", TypeDocument.RADIO_PANORAMIQUE, null, fichierSource("c.png"));

        assertEquals(2, service.rechercher(1L, null, null).size());
        assertEquals(1, service.rechercher(1L, "RADIO", null).size());
        assertEquals(1, service.rechercher(1L, "extraction", null).size());
        assertEquals(1, service.rechercher(1L, null, TypeDocument.BILAN).size());
        assertEquals(0, service.rechercher(1L, "radio", TypeDocument.BILAN).size());
    }

    @Test
    void modifyUpdatesMetadataOnly() {
        var document = service.importer(1L, "Radio", TypeDocument.RADIO_RETRO, null, fichierSource("r.png"));
        document.setTitre("  Radio rétro-alvéolaire ");
        document.setType(TypeDocument.AUTRE);

        assertTrue(service.modifier(document));

        var relu = repo.findById(document.getId());
        assertEquals("Radio rétro-alvéolaire", relu.getTitre());
        assertEquals(TypeDocument.AUTRE, relu.getType());

        document.setTitre(" ");
        assertThrows(ServiceException.class, () -> service.modifier(document));
    }

    @Test
    void refusesPathTraversal() {
        var piege = DocumentMedical.builder().cheminFichier("../../etc/passwd").build();
        assertThrows(ServiceException.class, () -> service.getFichier(piege));
    }

    @Test
    void validatorRecognisesExtensions() {
        assertTrue(DocumentMedicalValidator.isExtensionAutorisee("radio.PNG"));
        assertTrue(DocumentMedicalValidator.isExtensionAutorisee("bilan.pdf"));
        assertFalse(DocumentMedicalValidator.isExtensionAutorisee("script.exe"));
        assertFalse(DocumentMedicalValidator.isExtensionAutorisee("sans_extension"));
        assertTrue(DocumentMedicalValidator.isImage("photo.jpeg"));
        assertFalse(DocumentMedicalValidator.isImage("bilan.pdf"));
    }

    private static final class FakeDocumentRepo implements DocumentMedicalRepo {
        private final Map<Long, DocumentMedical> store = new LinkedHashMap<>();
        private long sequence = 1L;
        private boolean failOnSave;

        @Override public List<DocumentMedical> findAll() { return new ArrayList<>(store.values()); }
        @Override public DocumentMedical findById(Long identity) { return store.get(identity); }

        @Override
        public DocumentMedical save(DocumentMedical d) {
            if (failOnSave) {
                throw new RepositoryException("FK violation");
            }
            d.setId(sequence++);
            store.put(d.getId(), d);
            return d;
        }

        @Override
        public boolean update(DocumentMedical d) {
            var existant = store.get(d.getId());
            if (existant == null) {
                return false;
            }
            existant.setTitre(d.getTitre());
            existant.setType(d.getType());
            existant.setDescription(d.getDescription());
            return true;
        }

        @Override public boolean delete(DocumentMedical d) { return deleteById(d.getId()); }
        @Override public boolean deleteById(Long identity) { return store.remove(identity) != null; }

        @Override
        public List<DocumentMedical> findByDossier(Long idDm) {
            return store.values().stream().filter(d -> d.getIdDm().equals(idDm)).toList();
        }

        @Override
        public List<DocumentMedical> search(Long idDm, String motCle, TypeDocument type) {
            var mot = motCle == null ? "" : motCle.trim().toLowerCase();
            return findByDossier(idDm).stream()
                    .filter(d -> type == null || d.getType() == type)
                    .filter(d -> mot.isEmpty()
                            || d.getTitre().toLowerCase().contains(mot)
                            || (d.getDescription() != null && d.getDescription().toLowerCase().contains(mot)))
                    .toList();
        }
    }
}