package ma.dentalSoft.dto;

import java.math.BigDecimal;

/**
 * DTO de saisie d'un paiement (complet ou partiel) sur une facture.
 */
public record PaiementDTO(
        Long idFacture,
        BigDecimal montant
) {
}
