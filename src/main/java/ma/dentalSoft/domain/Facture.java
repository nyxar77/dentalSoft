package ma.dentalSoft.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entité métier représentant une facture liée à une consultation.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Facture {

    private Long id;
    private BigDecimal montantTotal;
    @Builder.Default
    private BigDecimal montantPaye = BigDecimal.ZERO;
    private LocalDate date;
    @Builder.Default
    private StatutFacture statut = StatutFacture.NON_PAYEE;
    private Long idConsultation;

    /**
     * Calcule le reste à payer (montantTotal - montantPaye).
     */
    public BigDecimal getResteAPayer() {
        var total = montantTotal != null ? montantTotal : BigDecimal.ZERO;
        var paye = montantPaye != null ? montantPaye : BigDecimal.ZERO;
        return total.subtract(paye);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Facture facture)) {
            return false;
        }
        return Objects.equals(id, facture.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
