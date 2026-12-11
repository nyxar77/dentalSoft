package ma.dentalSoft.repository.api;

import java.time.LocalDate;
import java.util.List;
import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;

/** Contrat de persistance des rendez-vous (réutilisé depuis le module Personne 4). */
public interface RDVRepo extends CrudRepo<RDV, Long> {

    boolean updateStatut(Long idRdv, StatutRDV nouveauStatut);

    List<RDV> findByMedecin(Long idMedecin);

    /**
     * RDV PLANIFIE ou CONFIRME du médecin, sans consultation déjà liée,
     * enrichis avec idPatient (jointure dossier_medical).
     */
    List<RDV> findDisponiblesPourConsultation(Long idMedecin, LocalDate dateMaxInclusive);
}
