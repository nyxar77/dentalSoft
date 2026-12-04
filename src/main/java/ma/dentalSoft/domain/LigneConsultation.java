package ma.dentalSoft.domain;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Ligne d'acte réalisé pendant une consultation (éventuellement liée à une dent).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LigneConsultation {

    private Long idLigne;
    private Long idConsultation;
    private Long idActe;
    private Integer numDent;
    private BigDecimal prixPatient;
    private Integer quantite = 1;

    /** Référence optionnelle chargée pour l'affichage. */
    private Acte acte;

    public LigneConsultation(Long idActe, Integer numDent, BigDecimal prixPatient) {
        this.idActe = idActe;
        this.numDent = numDent;
        this.prixPatient = prixPatient;
        this.quantite = 1;
    }

    public BigDecimal getMontantLigne() {
        if (prixPatient == null) return BigDecimal.ZERO;
        int q = quantite == null || quantite < 1 ? 1 : quantite;
        return prixPatient.multiply(BigDecimal.valueOf(q));
    }
}
