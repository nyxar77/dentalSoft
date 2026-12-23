
package ma.dentalSoft.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Certificat {

    private Integer id;
    private LocalDate date;
    private String contenu;
    private Integer dureeRepos;
    private Integer idConsultation;
}
