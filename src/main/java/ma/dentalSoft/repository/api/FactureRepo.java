package ma.dentalSoft.repository.api;

import java.util.Optional;
import ma.dentalSoft.domain.Facture;

/**
 * Contrat d'accès aux données des factures.
 */
public interface FactureRepo extends CrudRepo<Facture, Long> {

    Optional<Facture> findByConsultationId(Long idConsultation);
}
