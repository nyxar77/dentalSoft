package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.EtatDent;

public interface EtatDentRepo {

    /** Tous les états enregistrés pour un dossier médical, triés par numéro de dent. */
    List<EtatDent> findByDossier(Long idDm);

    EtatDent findByDossierAndDent(Long idDm, Integer numDent);

    /** Insère l'état de la dent, ou le met à jour s'il existe déjà (unique : id_dm + num_dent). */
    EtatDent saveOrUpdate(EtatDent etatDent);

    boolean deleteByDossierAndDent(Long idDm, Integer numDent);
}