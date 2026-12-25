package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.DocumentMedical;
import ma.dentalSoft.domain.TypeDocument;

public interface DocumentMedicalRepo extends CrudRepo<DocumentMedical, Long> {

    /** Documents d'un dossier médical, du plus récent au plus ancien. */
    List<DocumentMedical> findByDossier(Long idDm);

    /**
     * Recherche dans un dossier médical.
     *
     * @param motCle mot recherché dans le titre ou la description (ignoré si vide)
     * @param type   filtre par type de document (ignoré si null)
     */
    List<DocumentMedical> search(Long idDm, String motCle, TypeDocument type);
}