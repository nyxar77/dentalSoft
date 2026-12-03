package ma.dentalSoft.domain;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Acte dentaire du catalogue (tarif de base géré par l'administrateur).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Acte {

    private Long idActe;
    private String code;
    private String libelle;
    private String description;
    private BigDecimal prixDeBase;
    private Integer dureeEstimeeMin;
    private Boolean actif = Boolean.TRUE;

    public Acte(String code, String libelle, BigDecimal prixDeBase) {
        this.code = code;
        this.libelle = libelle;
        this.prixDeBase = prixDeBase;
        this.actif = Boolean.TRUE;
    }
}
