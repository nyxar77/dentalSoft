
package ma.dentalSoft.service.api;

import ma.dentalSoft.domain.Ordonnance;

import java.util.List;

public interface OrdonnanceService {

    List<Ordonnance> findAll();

    Ordonnance findById(Integer id);

    Ordonnance save(Ordonnance ordonnance);

    boolean update(Ordonnance ordonnance);

    boolean deleteById(Integer id);
}
