package ma.dentalSoft.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ConsultationDtoMapper;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.service.api.ConsultationService;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Première version du service Consultation (semaine 1).
 * - startFromRdv : crée une consultation EN_COURS
 * - addLigne : ajoute une ligne d'acte avec prix initialisé depuis le catalogue si besoin
 * La transaction complète (RDV → TERMINE + validations avancées) arrive en semaine 2.
 */
@AllArgsConstructor
public class ConsultationServiceImpl implements ConsultationService {

    private final ConsultationRepo consultationRepo;
    private final LigneConsultationRepo ligneRepo;
    private final ActeRepo acteRepo;

    @Override
    public ConsultationDetailsDto findById(Long idConsultation) {
        return ConsultationDtoMapper.toDetails(requireConsultation(idConsultation));
    }

    @Override
    public List<ConsultationSummaryDto> findByPatient(Long idPatient) {
        if (idPatient == null) {
            throw new ServiceException("L'identifiant du patient est obligatoire");
        }
        return consultationRepo.findByPatient(idPatient).stream()
                .map(ConsultationDtoMapper::toSummary)
                .toList();
    }

    @Override
    public List<ConsultationSummaryDto> findByMedecin(Long idMedecin) {
        if (idMedecin == null) {
            throw new ServiceException("L'identifiant du médecin est obligatoire");
        }
        return consultationRepo.findByMedecin(idMedecin).stream()
                .map(ConsultationDtoMapper::toSummary)
                .toList();
    }

    @Override
    public List<ConsultationSummaryDto> findByStatut(StatutConsultation statut) {
        if (statut == null) {
            throw new ServiceException("Le statut est obligatoire");
        }
        return consultationRepo.findByStatut(statut).stream()
                .map(ConsultationDtoMapper::toSummary)
                .toList();
    }

    @Override
    public ConsultationDetailsDto startFromRdv(ConsultationStartRequest request) {
        if (request == null) {
            throw new ServiceException("La requête de démarrage est obligatoire");
        }
        if (request.idPatient() == null) {
            throw new ServiceException("Le patient est obligatoire pour démarrer une consultation");
        }
        if (request.idMedecin() == null) {
            throw new ServiceException("Le médecin est obligatoire pour démarrer une consultation");
        }
        if (request.idRdv() != null) {
            var existing = consultationRepo.findByRdv(request.idRdv());
            if (existing != null) {
                throw new ServiceException(
                        "Une consultation existe déjà pour le rendez-vous " + request.idRdv());
            }
        }

        var consultation = new Consultation(request.idPatient(), request.idMedecin());
        consultation.setIdRdv(request.idRdv());
        consultation.setNoteMedecin(request.noteMedecin());
        consultation.setDateConsultation(LocalDateTime.now());
        consultation.setStatut(StatutConsultation.EN_COURS);

        var saved = consultationRepo.save(consultation);
        return ConsultationDtoMapper.toDetails(saved);
    }

    @Override
    public ConsultationDetailsDto addLigne(Long idConsultation, LigneConsultationRequest request) {
        var consultation = requireConsultation(idConsultation);
        if (consultation.getStatut() == StatutConsultation.TERMINEE
                || consultation.getStatut() == StatutConsultation.ANNULEE) {
            throw new ServiceException(
                    "Impossible d'ajouter une ligne à une consultation "
                            + consultation.getStatut().name().toLowerCase());
        }
        if (request == null || request.idActe() == null) {
            throw new ServiceException("L'acte est obligatoire pour une ligne de consultation");
        }

        Acte acte = acteRepo.findById(request.idActe());
        if (acte == null) {
            throw new ServiceException("Acte introuvable : " + request.idActe());
        }
        if (Boolean.FALSE.equals(acte.getActif())) {
            throw new ServiceException("L'acte '" + acte.getCode() + "' n'est plus actif");
        }

        validateNumDent(request.numDent());

        BigDecimal prix = request.prixPatient() != null
                ? request.prixPatient()
                : acte.getPrixDeBase();
        if (prix == null || prix.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Le prix patient doit être positif ou nul");
        }

        int quantite = request.quantite() == null || request.quantite() < 1 ? 1 : request.quantite();

        var ligne = new LigneConsultation();
        ligne.setIdConsultation(idConsultation);
        ligne.setIdActe(acte.getIdActe());
        ligne.setNumDent(request.numDent());
        ligne.setPrixPatient(prix);
        ligne.setQuantite(quantite);
        ligne.setActe(acte);

        ligneRepo.save(ligne);
        // Recharger pour avoir la vue complète
        return ConsultationDtoMapper.toDetails(requireConsultation(idConsultation));
    }

    @Override
    public ConsultationDetailsDto update(ConsultationUpdateRequest request) {
        if (request == null || request.idConsultation() == null) {
            throw new ServiceException("L'identifiant de la consultation est obligatoire");
        }
        var consultation = requireConsultation(request.idConsultation());
        if (request.noteMedecin() != null) {
            consultation.setNoteMedecin(request.noteMedecin());
        }
        consultationRepo.update(consultation);

        if (request.lignes() != null) {
            // Version simple semaine 1 : on remplace les lignes
            ligneRepo.deleteByConsultation(consultation.getIdConsultation());
            for (LigneConsultationRequest lr : request.lignes()) {
                addLigne(consultation.getIdConsultation(), lr);
            }
        }
        return ConsultationDtoMapper.toDetails(requireConsultation(request.idConsultation()));
    }

    private Consultation requireConsultation(Long id) {
        if (id == null) {
            throw new ServiceException("L'identifiant de la consultation est obligatoire");
        }
        var consultation = consultationRepo.findById(id);
        if (consultation == null) {
            throw new ServiceException("Consultation introuvable : " + id);
        }
        return consultation;
    }

    private void validateNumDent(Integer numDent) {
        if (numDent != null && (numDent < 11 || numDent > 48)) {
            throw new ServiceException(
                    "Le numéro de dent doit être compris entre 11 et 48 (notation FDI) ou null");
        }
    }
}
