package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.MouvementStock;

/**
 * Un mouvement de stock est un historique : il n'est ni modifié ni supprimé.
 */
public interface MouvementStockRepo {

    List<MouvementStock> findAll();

    List<MouvementStock> findByFourniture(Long idFourniture);

    /** Insertion simple (sans toucher au stock). */
    MouvementStock save(MouvementStock mouvement);

    /**
     * Enregistre le mouvement ET met à jour fournitures.quantite_stock dans UNE transaction JDBC :
     * soit les deux réussissent, soit rien n'est modifié.
     *
     * @throws ma.dentalSoft.exceptions.RepositoryException si la fourniture n'existe pas,
     *         si le stock est insuffisant pour une SORTIE, ou en cas d'erreur SQL
     */
    MouvementStock enregistrerMouvement(MouvementStock mouvement);
}