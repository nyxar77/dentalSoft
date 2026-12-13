
package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.Medicament;

public interface MedicamentRepo extends CrudRepo<Medicament, Integer> {

    List<Medicament> findByNomLike(String mc);

}
