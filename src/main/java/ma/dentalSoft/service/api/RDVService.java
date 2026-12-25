
package ma.dentalSoft.service.api;

import java.time.LocalDate;
import java.util.List;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;

public interface RDVService {

    List<RDV> findAll();

    RDV findById(Long idRdv);

    RDV creerRendezVous(RDV rdv);

    boolean modifierRendezVous(RDV rdv);

    boolean confirmerRendezVous(Long idRdv);

    boolean annulerRendezVous(Long idRdv);

    // Gestion de l'agenda

    List<RDV> findByDate(LocalDate date);

    List<RDV> findByPeriod(
            LocalDate dateDebut,
            LocalDate dateFin
    );

    List<RDV> findByMedecin(Long idMedecin);

    List<RDV> findByStatut(StatutRDV statut);
}
