package ma.dentalSoft.ui.controllers;

import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.service.api.ConsultationService;

/** Contrôleur (squelette) : Consultation (semaine 1). */
@AllArgsConstructor
public class ConsultationController {

    private final ConsultationService consultationService;

    public ConsultationDetailsDto getById(Long idConsultation) {
        return consultationService.findById(idConsultation);
    }

    public List<ConsultationSummaryDto> listByPatient(Long idPatient) {
        return consultationService.findByPatient(idPatient);
    }

    public List<ConsultationSummaryDto> listByMedecin(Long idMedecin) {
        return consultationService.findByMedecin(idMedecin);
    }

    public List<ConsultationSummaryDto> listByStatut(StatutConsultation statut) {
        return consultationService.findByStatut(statut);
    }

    public ConsultationDetailsDto startFromRdv(ConsultationStartRequest request) {
        return consultationService.startFromRdv(request);
    }

    public ConsultationDetailsDto addLigne(Long idConsultation, LigneConsultationRequest ligne) {
        return consultationService.addLigne(idConsultation, ligne);
    }

    public ConsultationDetailsDto update(ConsultationUpdateRequest request) {
        return consultationService.update(request);
    }
}
