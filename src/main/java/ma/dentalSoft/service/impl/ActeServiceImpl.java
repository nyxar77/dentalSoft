package ma.dentalSoft.service.impl;

import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.dto.ConsultationDtoMapper;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.dto.ActeDetailsDto;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.exceptions.ServiceException;

/** Implémentation complète du catalogue des actes (CRUD + validations). */
@AllArgsConstructor
public class ActeServiceImpl implements ActeService {

    private final ActeRepo acteRepo;

    @Override
    public List<ActeSummaryDto> findAll() {
        return acteRepo.findAll().stream().map(ConsultationDtoMapper::toSummary).toList();
    }

    @Override
    public List<ActeSummaryDto> findActifs() {
        return acteRepo.findActifs().stream().map(ConsultationDtoMapper::toSummary).toList();
    }

    @Override
    public ActeDetailsDto findById(Long idActe) {
        var acte = requireActe(idActe);
        return ConsultationDtoMapper.toDetails(acte);
    }

    @Override
    public ActeDetailsDto findByCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ServiceException("Le code de l'acte est obligatoire");
        }
        var acte = acteRepo.findByCode(code.trim());
        if (acte == null) {
            throw new ServiceException("Aucun acte trouvé pour le code : " + code);
        }
        return ConsultationDtoMapper.toDetails(acte);
    }

    @Override
    public List<ActeSummaryDto> findByLibelleLike(String motif) {
        return acteRepo.findByLibelleLike(motif).stream()
                .map(ConsultationDtoMapper::toSummary)
                .toList();
    }

    @Override
    public ActeDetailsDto create(ActeCreateRequest request) {
        validateCreate(request);
        if (acteRepo.findByCode(request.code().trim()) != null) {
            throw new ServiceException("Un acte avec le code '" + request.code() + "' existe déjà");
        }
        var acte = ConsultationDtoMapper.toActe(request);
        acte.setCode(request.code().trim().toUpperCase());
        var saved = acteRepo.save(acte);
        return ConsultationDtoMapper.toDetails(saved);
    }

    @Override
    public ActeDetailsDto update(ActeUpdateRequest request) {
        if (request == null || request.idActe() == null) {
            throw new ServiceException("L'identifiant de l'acte est obligatoire pour la mise à jour");
        }
        validateUpdate(request);
        var existing = requireActe(request.idActe());
        var other = acteRepo.findByCode(request.code().trim());
        if (other != null && !other.getIdActe().equals(existing.getIdActe())) {
            throw new ServiceException("Un autre acte utilise déjà le code '" + request.code() + "'");
        }
        ConsultationDtoMapper.apply(request, existing);
        existing.setCode(request.code().trim().toUpperCase());
        if (!acteRepo.update(existing)) {
            throw new ServiceException("Échec de la mise à jour de l'acte " + request.idActe());
        }
        return ConsultationDtoMapper.toDetails(existing);
    }

    @Override
    public boolean deleteById(Long idActe) {
        requireActe(idActe);
        return acteRepo.deleteById(idActe);
    }

    private Acte requireActe(Long idActe) {
        if (idActe == null) {
            throw new ServiceException("L'identifiant de l'acte est obligatoire");
        }
        var acte = acteRepo.findById(idActe);
        if (acte == null) {
            throw new ServiceException("Aucun acte trouvé pour l'identifiant " + idActe);
        }
        return acte;
    }

    private void validateCreate(ActeCreateRequest request) {
        if (request == null) {
            throw new ServiceException("La requête de création d'acte est obligatoire");
        }
        validateCommon(request.code(), request.libelle(), request.prixDeBase(), request.dureeEstimeeMin());
    }

    private void validateUpdate(ActeUpdateRequest request) {
        validateCommon(request.code(), request.libelle(), request.prixDeBase(), request.dureeEstimeeMin());
    }

    private void validateCommon(String code, String libelle, BigDecimal prix, Integer duree) {
        if (code == null || code.isBlank()) {
            throw new ServiceException("Le code de l'acte est obligatoire");
        }
        if (code.trim().length() > 30) {
            throw new ServiceException("Le code de l'acte ne peut pas dépasser 30 caractères");
        }
        if (libelle == null || libelle.isBlank()) {
            throw new ServiceException("Le libellé de l'acte est obligatoire");
        }
        if (libelle.trim().length() > 200) {
            throw new ServiceException("Le libellé ne peut pas dépasser 200 caractères");
        }
        if (prix == null) {
            throw new ServiceException("Le prix de base est obligatoire");
        }
        if (prix.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Le prix de base ne peut pas être négatif");
        }
        if (duree != null && duree <= 0) {
            throw new ServiceException("La durée estimée doit être strictement positive");
        }
    }
}
