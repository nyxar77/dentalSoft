package ma.dentalSoft.domain;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Ordonnance {

    private Long id;
    private LocalDate date;
    private Long idConsultation;
}
