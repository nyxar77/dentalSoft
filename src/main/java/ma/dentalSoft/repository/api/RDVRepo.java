package ma.dentalSoft.repository.api;

import java.time.LocalDate;
import java.util.List;
import ma.dentalSoft.domain.RDV;

/**
 * Contrat RDV étendu pour le module Consultation.
 * Hérite du contrat de base {@link RDVRepository} (module Rendez-vous) et ajoute
 * les requêtes nécessaires au démarrage d'une consultation.
 */
public interface RDVRepo extends RDVRepository {

    List<RDV> findByMedecin(Long idMedecin);

    /**
     * RDV PLANIFIE ou CONFIRME du médecin, sans consultation déjà liée,
     * enrichis avec idPatient (jointure dossier_medical).
     */
    List<RDV> findDisponiblesPourConsultation(Long idMedecin, LocalDate dateMaxInclusive);
}
