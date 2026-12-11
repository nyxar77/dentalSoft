package ma.dentalSoft.service.validation;

import java.math.BigDecimal;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Règles de validation métier du catalogue des actes dentaires.
 */
public final class ActeValidator {

    private static final int MAX_CODE = 30;
    private static final int MAX_LIBELLE = 200;

    private ActeValidator() {
    }

    public static void validateCreate(ActeCreateRequest request) {
        if (request == null) {
            throw new ServiceException("La requête de création d'acte est obligatoire");
        }
        validateCommon(request.code(), request.libelle(), request.prixDeBase(), request.dureeEstimeeMin());
    }

    public static void validateUpdate(ActeUpdateRequest request) {
        if (request == null || request.idActe() == null) {
            throw new ServiceException("L'identifiant de l'acte est obligatoire pour la mise à jour");
        }
        validateCommon(request.code(), request.libelle(), request.prixDeBase(), request.dureeEstimeeMin());
    }

    public static void validateCommon(String code, String libelle, BigDecimal prix, Integer duree) {
        if (code == null || code.isBlank()) {
            throw new ServiceException("Le code de l'acte est obligatoire");
        }
        if (code.trim().length() > MAX_CODE) {
            throw new ServiceException("Le code de l'acte ne peut pas dépasser " + MAX_CODE + " caractères");
        }
        if (libelle == null || libelle.isBlank()) {
            throw new ServiceException("Le libellé de l'acte est obligatoire");
        }
        if (libelle.trim().length() > MAX_LIBELLE) {
            throw new ServiceException("Le libellé ne peut pas dépasser " + MAX_LIBELLE + " caractères");
        }
        if (prix == null) {
            throw new ServiceException("Le prix de base est obligatoire");
        }
        if (prix.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Le prix de base ne peut pas être négatif");
        }
        if (duree != null && duree <= 0) {
            throw new ServiceException("La durée estimée doit être strictement positive");
        }
    }
}
