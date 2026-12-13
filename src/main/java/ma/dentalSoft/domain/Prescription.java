package ma.dentalSoft.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Prescription {

    private Long id;
    private String posologie;
    private Long idOrdonnance;
    private Integer idMedicament;
}
