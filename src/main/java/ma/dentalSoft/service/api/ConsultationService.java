package ma.dentalSoft.service.api;

import java.util.List;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.domain.StatutConsultation;


public interface ConsultationService {

    ConsultationDetailsDto findById(Long idConsultation);

    List<ConsultationSummaryDto> findByPatient(Long idPatient);

    List<ConsultationSummaryDto> findByMedecin(Long idMedecin);

    List<ConsultationSummaryDto> findByStatut(StatutConsultation statut);

    ConsultationDetailsDto startFromRdv(ConsultationStartRequest request);

    ConsultationDetailsDto addLigne(Long idConsultation, LigneConsultationRequest ligne);

    ConsultationDetailsDto update(ConsultationUpdateRequest request);
}
