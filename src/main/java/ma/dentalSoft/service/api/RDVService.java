
package ma.dentalSoft.service.api;

import java.util.List;

import ma.dentalSoft.domain.RDV;

public interface RDVService {

    List<RDV> findAll();

    RDV findById(Long idRdv);

    RDV creerRendezVous(RDV rdv);

    boolean modifierRendezVous(RDV rdv);

    boolean confirmerRendezVous(Long idRdv);


    boolean annulerRendezVous(Long idRdv);
}
