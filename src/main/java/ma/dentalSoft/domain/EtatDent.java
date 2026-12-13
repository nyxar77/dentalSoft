package ma.dentalSoft.domain;

import java.time.LocalDateTime;
import java.util.Objects;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EtatDent {

    private Long id;
    private Integer numDent;
    private StatutDent statut;
    private String remarque;
    private LocalDateTime dateMaj;
    private Long idDm;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EtatDent etat)) return false;
        return Objects.equals(id, etat.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}