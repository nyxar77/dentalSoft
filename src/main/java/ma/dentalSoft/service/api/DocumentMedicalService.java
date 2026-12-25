package ma.dentalSoft.service.api;

import java.nio.file.Path;
import java.util.List;

import ma.dentalSoft.domain.DocumentMedical;
import ma.dentalSoft.domain.TypeDocument;

public interface DocumentMedicalService {

    List<DocumentMedical> findByDossier(Long idDm);

    /** Recherche par mot-clé (titre / description) et/ou par type. Les deux filtres sont optionnels. */
    List<DocumentMedical> rechercher(Long idDm, String motCle, TypeDocument type);

    /** Copie le fichier dans le dossier de stockage et enregistre le document. */
    DocumentMedical importer(Long idDm, String titre, TypeDocument type, String description, Path fichierSource);

    /** Modifie le titre, le type et la description (pas le fichier). */
    boolean modifier(DocumentMedical document);

    /** Supprime l'enregistrement puis le fichier stocké. */
    boolean supprimer(Long idDocument);

    /** Chemin réel du fichier stocké pour un document. */
    Path getFichier(DocumentMedical document);
}