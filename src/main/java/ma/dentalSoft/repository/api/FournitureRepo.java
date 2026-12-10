package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.CategorieFourniture;
import ma.dentalSoft.domain.Fourniture;

public interface FournitureRepo extends CrudRepo<Fourniture, Long> {

    List<Fourniture> findByNomLike(String mc);

    List<Fourniture> findByCategorie(CategorieFourniture categorie);

    /** Fournitures dont quantite_stock <= seuil_alerte. */
    List<Fourniture> findStockBas();
}