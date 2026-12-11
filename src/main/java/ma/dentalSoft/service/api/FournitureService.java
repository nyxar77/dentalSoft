package ma.dentalSoft.service.api;

import java.util.List;
import ma.dentalSoft.domain.CategorieFourniture;
import ma.dentalSoft.domain.Fourniture;

public interface FournitureService {

    List<Fourniture> findAll();

    Fourniture findById(Long id);

    Fourniture save(Fourniture fourniture);

    boolean update(Fourniture fourniture);

    boolean deleteById(Long id);

    List<Fourniture> findByNomLike(String mc);

    List<Fourniture> findByCategorie(CategorieFourniture categorie);

    List<Fourniture> findStockBas();
}