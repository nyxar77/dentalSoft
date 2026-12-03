package ma.dentalSoft.service.api;

import java.util.List;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.domain.StatutConsultation;

/**
 * Cas d'utilisation des consultations.
 * Semaine 1 : interface complète + première version de startFromRdv et ajout de lignes.
 */
public interface ConsultationService {

    ConsultationDetailsDto findById(Long idConsultation);

    List<ConsultationSummaryDto> findByPatient(Long idPatient);

    List<ConsultationSummaryDto> findByMedecin(Long idMedecin);

    List<ConsultationSummaryDto> findByStatut(StatutConsultation statut);

    /**
     * Démarre une consultation, éventuellement liée à un RDV.
     * Version initiale (semaine 1) : crée la consultation EN_COURS sans modifier le RDV.
     */
    ConsultationDetailsDto startFromRdv(ConsultationStartRequest request);

    /**
     * Ajoute une ligne d'acte à une consultation existante.
     * Version basique (semaine 1).
     */
    ConsultationDetailsDto addLigne(Long idConsultation, LigneConsultationRequest ligne);

    /** Mise à jour de la note et/ou des lignes (sera enrichie en semaine 2). */
    ConsultationDetailsDto update(ConsultationUpdateRequest request);
}
