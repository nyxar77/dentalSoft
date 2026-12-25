package ma.dentalSoft.service.api;

import java.util.List;
import ma.dentalSoft.domain.EtatDent;
import ma.dentalSoft.domain.StatutDent;

public interface EtatDentService {

    /**
     * L'odontogramme complet d'un dossier : toujours 32 dents (ordre d'affichage FDI).
     * Une dent jamais renseignée est retournée avec le statut SAINE et un id null.
     */
    List<EtatDent> getOdontogramme(Long idDm);

    EtatDent mettreAJour(Long idDm, Integer numDent, StatutDent statut, String remarque);
}