package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.LigneConsultation;

/** Contrat de persistance des lignes de consultation. */
public interface LigneConsultationRepo extends CrudRepo<LigneConsultation, Long> {

    List<LigneConsultation> findByConsultation(Long idConsultation);

    boolean deleteByConsultation(Long idConsultation);
}
