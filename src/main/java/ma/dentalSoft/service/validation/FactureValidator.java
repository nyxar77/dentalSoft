package ma.dentalSoft.service.validation;

import java.math.BigDecimal;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.dto.PaiementDTO;

/**
 * Règles de validation métier pour la facturation et les paiements.
 */
public final class FactureValidator {

    private FactureValidator() {
    }

    public static void validateCreation(FactureCreateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les données de création de la facture sont obligatoires");
        }
        if (dto.idConsultation() == null || dto.idConsultation() <= 0) {
            throw new IllegalArgumentException("L'identifiant de la consultation est invalide");
        }
        if (dto.montantTotal() == null || dto.montantTotal().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le montant total doit être supérieur ou égal à 0");
        }
    }

    public static void validateMontants(BigDecimal montantTotal, BigDecimal montantPaye) {
        if (montantTotal == null || montantTotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le montant total doit être supérieur ou égal à 0");
        }
        if (montantPaye == null || montantPaye.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le montant payé ne peut pas être négatif");
        }
        if (montantPaye.compareTo(montantTotal) > 0) {
            throw new IllegalArgumentException("Le montant payé ne peut pas dépasser le montant total");
        }
    }

    public static void validatePaiementRequest(PaiementDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les informations de paiement sont obligatoires");
        }
        if (dto.idFacture() == null || dto.idFacture() <= 0) {
            throw new IllegalArgumentException("L'identifiant de la facture est invalide");
        }
        if (dto.montant() == null || dto.montant().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant du versement doit être strictement positif");
        }
    }

    public static StatutFacture determinerStatut(BigDecimal montantTotal, BigDecimal montantPaye) {
        validateMontants(montantTotal, montantPaye);
        if (montantPaye.compareTo(BigDecimal.ZERO) == 0) {
            return StatutFacture.NON_PAYEE;
        }
        if (montantPaye.compareTo(montantTotal) == 0) {
            return StatutFacture.PAYEE;
        }
        return StatutFacture.PARTIELLE;
    }
}
