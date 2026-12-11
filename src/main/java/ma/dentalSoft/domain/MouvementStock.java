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
public class MouvementStock {

    private Long id;
    private TypeMouvement type;
    private Integer quantite;
    private LocalDateTime dateMouvement;
    private String motif;
    private Long idFourniture;
    private Long idUser;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MouvementStock mouvement)) return false;
        return Objects.equals(id, mouvement.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}