package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.MouvementStock;

public interface MouvementStockRepo {

    List<MouvementStock> findAll();

    List<MouvementStock> findByFourniture(Long idFourniture);

    MouvementStock save(MouvementStock mouvement);
}