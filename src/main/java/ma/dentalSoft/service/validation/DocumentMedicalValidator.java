package ma.dentalSoft.service.validation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

import ma.dentalSoft.domain.TypeDocument;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Règles de validation des documents médicaux (radiographies, bilans, consentements...).
 */
public final class DocumentMedicalValidator {

    public static final long TAILLE_MAX_OCTETS = 50L * 1024 * 1024; // 50 Mo

    private static final int MAX_TITRE = 200;
    private static final int MAX_DESCRIPTION = 2000;
    private static final Set<String> EXTENSIONS_IMAGES = Set.of("png", "jpg", "jpeg", "gif", "bmp");
    private static final Set<String> EXTENSIONS_AUTORISEES = Set.of("png", "jpg", "jpeg", "gif", "bmp", "pdf");

    private DocumentMedicalValidator() {
    }

    public static String extension(String nomFichier) {
        if (nomFichier == null) {
            return "";
        }
        var point = nomFichier.lastIndexOf('.');
        return point < 0 ? "" : nomFichier.substring(point + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean isExtensionAutorisee(String nomFichier) {
        return EXTENSIONS_AUTORISEES.contains(extension(nomFichier));
    }

    public static boolean isImage(String nomFichier) {
        return EXTENSIONS_IMAGES.contains(extension(nomFichier));
    }

    public static void validateMetadonnees(String titre, TypeDocument type, String description) {
        if (titre == null || titre.isBlank()) {
            throw new ServiceException("Le titre du document est obligatoire");
        }
        if (titre.length() > MAX_TITRE) {
            throw new ServiceException("Le titre ne doit pas dépasser " + MAX_TITRE + " caractères");
        }
        if (type == null) {
            throw new ServiceException("Le type du document est obligatoire");
        }
        if (description != null && description.length() > MAX_DESCRIPTION) {
            throw new ServiceException("La description ne doit pas dépasser " + MAX_DESCRIPTION + " caractères");
        }
    }

    public static void validateFichierSource(Path source) {
        if (source == null) {
            throw new ServiceException("Veuillez choisir un fichier à importer");
        }
        if (!Files.isRegularFile(source)) {
            throw new ServiceException("Le fichier sélectionné est introuvable");
        }
        var nom = source.getFileName().toString();
        if (!isExtensionAutorisee(nom)) {
            throw new ServiceException("Type de fichier non autorisé (images PNG, JPG, GIF, BMP ou PDF)");
        }
        try {
            if (Files.size(source) > TAILLE_MAX_OCTETS) {
                throw new ServiceException("Le fichier dépasse la taille maximale de 50 Mo");
            }
        } catch (IOException e) {
            throw new ServiceException("Impossible de lire le fichier sélectionné", e);
        }
    }
}