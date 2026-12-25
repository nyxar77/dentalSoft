
package ma.dentalSoft.repository.api;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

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

    // Gestion de l'agenda

    List<RDV> findByDate(LocalDate date);

    List<RDV> findByPeriod(
            LocalDate dateDebut,
            LocalDate dateFin
    );

    List<RDV> findByMedecin(Long idMedecin);

    List<RDV> findByStatut(StatutRDV statut);
}
