package ma.dentalSoft.repository.api;

import java.util.List;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.StatutConsultation;

/** Contrat de persistance des consultations. */
public interface ConsultationRepo extends CrudRepo<Consultation, Long> {

    List<Consultation> findByPatient(Long idPatient);

    List<Consultation> findByMedecin(Long idMedecin);

    List<Consultation> findByStatut(StatutConsultation statut);

    Consultation findByRdv(Long idRdv);
}
