package ma.dentalSoft.service.impl;

import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeDetailsDto;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.dto.ConsultationDtoMapper;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.validation.ActeValidator;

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
        return ConsultationDtoMapper.toDetails(requireActe(idActe));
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
        ActeValidator.validateCreate(request);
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
        ActeValidator.validateUpdate(request);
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
}
