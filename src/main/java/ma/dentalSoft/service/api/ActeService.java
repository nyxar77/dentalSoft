package ma.dentalSoft.service.api;

import java.util.List;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.dto.ActeDetailsDto;
import ma.dentalSoft.dto.ActeSummaryDto;

/** Cas d'utilisation du catalogue des actes dentaires. */
public interface ActeService {

    List<ActeSummaryDto> findAll();

    List<ActeSummaryDto> findActifs();

    ActeDetailsDto findById(Long idActe);

    ActeDetailsDto findByCode(String code);

    List<ActeSummaryDto> findByLibelleLike(String motif);

    ActeDetailsDto create(ActeCreateRequest request);

    ActeDetailsDto update(ActeUpdateRequest request);

    boolean deleteById(Long idActe);
}
