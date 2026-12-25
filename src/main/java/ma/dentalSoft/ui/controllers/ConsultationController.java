package ma.dentalSoft.ui.controllers;

import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.RdvDisponibleDto;
import ma.dentalSoft.service.api.ConsultationService;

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

    public List<RdvDisponibleDto> listRdvDisponibles(Long idMedecin) {
        return consultationService.listRdvDisponibles(idMedecin);
    }

    public ConsultationDetailsDto start(ConsultationStartRequest request) {
        return consultationService.startFromRdv(request);
    }

    /** Démarrage libre : la requête doit avoir idRdv == null (patient + médecin obligatoires). */
    public ConsultationDetailsDto startWithoutRdv(Long idPatient, Long idMedecin, String noteMedecin) {
        return start(new ConsultationStartRequest(null, idPatient, idMedecin, noteMedecin));
    }

    public ConsultationDetailsDto startFromRdv(ConsultationStartRequest request) {
        return start(request);
    }

    public ConsultationDetailsDto addLigne(Long idConsultation, LigneConsultationRequest ligne) {
        return consultationService.addLigne(idConsultation, ligne);
    }

    public ConsultationDetailsDto removeLigne(Long idConsultation, Long idLigne) {
        return consultationService.removeLigne(idConsultation, idLigne);
    }

    public ConsultationDetailsDto update(ConsultationUpdateRequest request) {
        return consultationService.update(request);
    }

    public ConsultationDetailsDto terminer(Long idConsultation) {
        return consultationService.terminer(idConsultation);
    }

    public ConsultationDetailsDto annuler(Long idConsultation) {
        return consultationService.annuler(idConsultation);
    }
}
