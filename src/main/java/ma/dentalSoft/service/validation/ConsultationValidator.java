package ma.dentalSoft.service.validation;

import java.math.BigDecimal;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Règles de validation métier des consultations et de leurs lignes d'actes.
 */
public final class ConsultationValidator {

    private static final int FDI_MIN = 11;
    private static final int FDI_MAX = 48;

    private ConsultationValidator() {
    }

    public static void validateStart(ConsultationStartRequest request) {
        if (request == null) {
            throw new ServiceException("La requête de démarrage est obligatoire");
        }
        if (request.idPatient() == null) {
            throw new ServiceException("Le patient est obligatoire pour démarrer une consultation");
        }
        if (request.idMedecin() == null) {
            throw new ServiceException("Le médecin est obligatoire pour démarrer une consultation");
        }
    }

    public static void validateLigne(LigneConsultationRequest request) {
        if (request == null) {
            throw new ServiceException("La ligne de consultation est obligatoire");
        }
        if (request.idActe() == null) {
            throw new ServiceException("L'acte est obligatoire pour une ligne de consultation");
        }
        validateNumDent(request.numDent());
        if (request.prixPatient() != null && request.prixPatient().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Le prix patient doit être positif ou nul");
        }
        if (request.quantite() != null && request.quantite() < 1) {
            throw new ServiceException("La quantité doit être au moins égale à 1");
        }
    }

    public static void validateNumDent(Integer numDent) {
        // FDI : quadrant 1 à 4, puis dent 1 à 8 (19, 20, 29... n'existent pas)
        if (numDent != null && (numDent < FDI_MIN || numDent > FDI_MAX
                || numDent % 10 < 1 || numDent % 10 > 8)) {
            throw new ServiceException(
                    "Le numéro de dent doit être compris entre "
                            + FDI_MIN + " et " + FDI_MAX + " (notation FDI : 11-18, 21-28, 31-38, 41-48)");
        }
    }

    public static void requireEnCours(StatutConsultation statut, String action) {
        if (statut == StatutConsultation.TERMINEE || statut == StatutConsultation.ANNULEE) {
            throw new ServiceException(
                    "Impossible de " + action + " une consultation "
                            + statut.name().toLowerCase());
        }
    }
}
