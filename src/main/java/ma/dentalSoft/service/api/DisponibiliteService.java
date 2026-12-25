
package ma.dentalSoft.service.api;

import java.time.LocalDate;
import java.time.LocalTime;

public interface DisponibiliteService {

    boolean verifierDisponibilite(
            Long idMedecin,
            LocalDate date,
            LocalTime heure
    );
}
