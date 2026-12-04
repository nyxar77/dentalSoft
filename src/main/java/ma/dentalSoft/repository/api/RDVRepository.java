package ma.dentalSoft.repository.api;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;

public interface RDVRepository extends CrudRepo<RDV, Long> {

    boolean updateStatut(Long idRdv, StatutRDV nouveauStatut);
}