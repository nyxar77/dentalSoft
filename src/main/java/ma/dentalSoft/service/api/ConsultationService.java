package ma.dentalSoft.service.api;

import java.util.List;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.RdvDisponibleDto;

/**
 * Cas d'utilisation du module Consultation.
 * Démarrage possible avec ou sans RDV ; clôture met le RDV associé à TERMINE.
 */
public interface ConsultationService {

    ConsultationDetailsDto findById(Long idConsultation);

    List<ConsultationSummaryDto> findByPatient(Long idPatient);

    List<ConsultationSummaryDto> findByMedecin(Long idMedecin);

    List<ConsultationSummaryDto> findByStatut(StatutConsultation statut);

    /**
     * RDV PLANIFIE/CONFIRME sans consultation liée (filtrable par médecin).
     */
    List<RdvDisponibleDto> listRdvDisponibles(Long idMedecin);

    /**
     * Démarre une consultation.
     * Si idRdv est renseigné : charge le RDV, résout patient/médecin, refuse si déjà lié.
     * Si idRdv est null : démarrage libre (idPatient + idMedecin obligatoires).
     */
    ConsultationDetailsDto startFromRdv(ConsultationStartRequest request);

    ConsultationDetailsDto addLigne(Long idConsultation, LigneConsultationRequest ligne);

    ConsultationDetailsDto removeLigne(Long idConsultation, Long idLigne);

    ConsultationDetailsDto update(ConsultationUpdateRequest request);

    /**
     * Clôture (TERMINEE) et, si un RDV est lié, passe ce RDV à TERMINE (même transaction).
     */
    ConsultationDetailsDto terminer(Long idConsultation);

    ConsultationDetailsDto annuler(Long idConsultation);
}
