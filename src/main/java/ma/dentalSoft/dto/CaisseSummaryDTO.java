package ma.dentalSoft.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Synthèse financière de la caisse pour le module Facturation, Paiements &amp; Caisse.
 */
public record CaisseSummaryDTO(
        int nombreFactures,
        int nombrePayees,
        int nombrePartielles,
        int nombreNonPayees,
        BigDecimal totalFacture,
        BigDecimal totalEncaisse,
        BigDecimal totalResteAPayer
) {

    /**
     * Retourne le taux d'encaissement en pourcentage (0 à 100).
     */
    public BigDecimal getTauxEncaissement() {
        if (totalFacture == null || totalFacture.compareTo(BigDecimal.ZERO) <= 0 || totalEncaisse == null) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return totalEncaisse
                .multiply(BigDecimal.valueOf(100))
                .divide(totalFacture, 1, RoundingMode.HALF_UP);
    }
}
