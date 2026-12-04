package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.Acte;

/** Contrat de persistance du catalogue des actes dentaires. */
public interface ActeRepo extends CrudRepo<Acte, Long> {

    Acte findByCode(String code);

    List<Acte> findByLibelleLike(String motif);

    List<Acte> findActifs();
}
