
package ma.dentalSoft.domain;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(of = "idRdv")
public class RDV {

    private Long idRdv;

    private LocalDate date;

    private LocalTime heure;

    private String motif;

    private StatutRDV statut;

    private Long idSecretaire;

    private Long idMedecin;

    private Long idDm;
}
