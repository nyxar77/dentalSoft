package ma.dentalSoft.service.api;

import ma.dentalSoft.domain.Medicament;
import java.util.List;

public interface MedicamentService {

    List<Medicament> findAll();

    Medicament findById(Integer id);

    Medicament save(Medicament medicament);

    boolean update(Medicament medicament);

    boolean deleteById(Integer id);

    List<Medicament> findByNomLike(String mc);
}