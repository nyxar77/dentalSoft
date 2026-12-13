
package ma.dentalSoft.domain;

import java.math.BigDecimal;
import java.util.Objects;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Java Bean
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Medicament {

    private Integer id;
    private String nom;
    private String fournisseur;
    private BigDecimal prixEstime;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Medicament medicament)) return false;
        return Objects.equals(id, medicament.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
