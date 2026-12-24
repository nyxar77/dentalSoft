package ma.dentalSoft.service.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import ma.dentalSoft.domain.DocumentMedical;
import ma.dentalSoft.domain.TypeDocument;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.DocumentMedicalRepo;
import ma.dentalSoft.service.api.DocumentMedicalService;
import ma.dentalSoft.service.validation.DocumentMedicalValidator;

public class DocumentMedicalServiceImpl implements DocumentMedicalService {

    private final DocumentMedicalRepo documentRepo;
    private final Path dossierStockage;

    /**
     * @param dossierStockage dossier racine où sont copiés les fichiers (ex. Paths.get("documents_medicaux"))
     */
    public DocumentMedicalServiceImpl(DocumentMedicalRepo documentRepo, Path dossierStockage) {
        this.documentRepo = Objects.requireNonNull(documentRepo, "Le repository des documents est obligatoire");
        this.dossierStockage = Objects.requireNonNull(dossierStockage, "Le dossier de stockage est obligatoire")
                .toAbsolutePath().normalize();
    }

    @Override
    public List<DocumentMedical> findByDossier(Long idDm) {
        if (idDm == null) {
            throw new ServiceException("Le dossier médical est obligatoire");
        }
        return documentRepo.findByDossier(idDm);
    }

    @Override
    public List<DocumentMedical> rechercher(Long idDm, String motCle, TypeDocument type) {
        if (idDm == null) {
            throw new ServiceException("Le dossier médical est obligatoire");
        }
        return documentRepo.search(idDm, motCle, type);
    }

    @Override
    public DocumentMedical importer(
            Long idDm, String titre, TypeDocument type, String description, Path fichierSource) {

        if (idDm == null) {
            throw new ServiceException("Le dossier médical est obligatoire");
        }
        DocumentMedicalValidator.validateMetadonnees(titre, type, description);
        DocumentMedicalValidator.validateFichierSource(fichierSource);

        // Chemin relatif stocké en base : <idDm>/<uuid>_<nom_nettoyé>
        var nomOriginal = fichierSource.getFileName().toString();
        var relatif = Paths.get(String.valueOf(idDm), UUID.randomUUID() + "_" + nettoyerNom(nomOriginal));
        var cible = dossierStockage.resolve(relatif);

        try {
            Files.createDirectories(cible.getParent());
            Files.copy(fichierSource, cible, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ServiceException("Impossible de copier le fichier dans le dossier de stockage", e);
        }

        var document = DocumentMedical.builder()
                .titre(titre.trim())
                .type(type)
                .description(description == null || description.isBlank() ? null : description.trim())
                .cheminFichier(relatif.toString().replace('\\', '/'))
                .idDm(idDm)
                .build();

        try {
            return documentRepo.save(document);
        } catch (RepositoryException e) {
            supprimerFichierSilencieusement(cible); // pas de fichier orphelin si la base refuse
            throw new ServiceException("Impossible d'enregistrer le document (dossier médical introuvable ?)", e);
        }
    }

    @Override
    public boolean modifier(DocumentMedical document) {
        if (document == null || document.getId() == null) {
            throw new ServiceException("L'identifiant du document est obligatoire pour la modification");
        }
        DocumentMedicalValidator.validateMetadonnees(
                document.getTitre(), document.getType(), document.getDescription());
        document.setTitre(document.getTitre().trim());
        return documentRepo.update(document);
    }

    @Override
    public boolean supprimer(Long idDocument) {
        if (idDocument == null) {
            throw new ServiceException("L'identifiant du document est obligatoire");
        }
        var document = documentRepo.findById(idDocument);
        if (document == null) {
            return false;
        }
        var supprime = documentRepo.deleteById(idDocument);
        if (supprime) {
            supprimerFichierSilencieusement(getFichier(document));
        }
        return supprime;
    }

    @Override
    public Path getFichier(DocumentMedical document) {
        if (document == null || document.getCheminFichier() == null) {
            throw new ServiceException("Document sans fichier");
        }
        var fichier = dossierStockage.resolve(document.getCheminFichier()).normalize();
        if (!fichier.startsWith(dossierStockage)) { // protection contre un chemin du type ../../
            throw new ServiceException("Chemin de fichier invalide");
        }
        return fichier;
    }

    private static String nettoyerNom(String nom) {
        var propre = nom.replaceAll("[^a-zA-Z0-9._-]", "_");
        return propre.length() > 100 ? propre.substring(propre.length() - 100) : propre;
    }

    private static void supprimerFichierSilencieusement(Path fichier) {
        try {
            Files.deleteIfExists(fichier);
        } catch (IOException e) {
            System.err.println("Impossible de supprimer le fichier " + fichier + " : " + e.getMessage());
        }
    }
}