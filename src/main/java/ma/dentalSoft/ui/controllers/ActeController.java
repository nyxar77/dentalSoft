package ma.dentalSoft.ui.controllers;

import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.dto.ActeDetailsDto;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.service.api.ActeService;

/** Contrôleur (squelette) : Acte (semaine 1). */
@AllArgsConstructor
public class ActeController {

    private final ActeService acteService;

    public List<ActeSummaryDto> listAll() {
        return acteService.findAll();
    }

    public List<ActeSummaryDto> listActifs() {
        return acteService.findActifs();
    }

    public ActeDetailsDto getById(Long idActe) {
        return acteService.findById(idActe);
    }

    public ActeDetailsDto create(ActeCreateRequest request) {
        return acteService.create(request);
    }

    public ActeDetailsDto update(ActeUpdateRequest request) {
        return acteService.update(request);
    }

    public boolean delete(Long idActe) {
        return acteService.deleteById(idActe);
    }
}
