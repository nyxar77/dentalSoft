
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

    private Integer id;
    private String posologie;
    private Integer idOrdonnance;
    private Integer idMedicament;
}
