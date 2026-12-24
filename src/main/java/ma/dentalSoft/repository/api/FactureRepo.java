package ma.dentalSoft.repository.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.StatutFacture;

/**
 * Contrat d'accès aux données des factures.
 */
public interface FactureRepo extends CrudRepo<Facture, Long> {

    Optional<Facture> findByConsultationId(Long idConsultation);

    List<Facture> findByStatut(StatutFacture statut);

    List<Facture> findImpayees();

    List<Facture> findByDateBetween(LocalDate dateDebut, LocalDate dateFin);
}
