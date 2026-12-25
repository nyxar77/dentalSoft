package ma.dentalSoft.service.api;

import java.util.List;
import ma.dentalSoft.domain.MouvementStock;

public interface StockService {

    MouvementStock enregistrerEntree(Long idFourniture, int quantite, String motif, Long idUser);

    MouvementStock enregistrerSortie(Long idFourniture, int quantite, String motif, Long idUser);

    List<MouvementStock> historique();

    List<MouvementStock> historique(Long idFourniture);
}