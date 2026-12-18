
package ma.dentalSoft.repository.api;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;

import java.time.LocalDate;
import java.time.LocalTime;

public interface RDVRepository extends CrudRepo<RDV, Long> {

    boolean updateStatut(Long idRdv, StatutRDV nouveauStatut);


    boolean existeRendezVousPourMedecin(
            Long idMedecin,
            LocalDate date,
            LocalTime heure
    );


    boolean existeAutreRendezVousPourMedecin(
            Long idMedecin,
            LocalDate date,
            LocalTime heure,
            Long idRdvExclu
    );
}
