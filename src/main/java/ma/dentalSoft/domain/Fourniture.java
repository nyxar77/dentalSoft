package ma.dentalSoft.domain;

import java.math.BigDecimal;
import java.util.Objects;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Fourniture {

    private Long id;
    private String nom;
    private CategorieFourniture categorie;
    private Integer quantiteStock;
    private Integer seuilAlerte;
    private String fournisseur;
    private BigDecimal prixUnitaire;

    /** Le stock est bas dès que quantite_stock <= seuil_alerte. */
    public boolean isStockBas() {
        return quantiteStock != null && seuilAlerte != null && quantiteStock <= seuilAlerte;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Fourniture fourniture)) return false;
        return Objects.equals(id, fourniture.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}