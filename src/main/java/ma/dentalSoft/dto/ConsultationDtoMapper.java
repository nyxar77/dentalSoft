package ma.dentalSoft.dto;

import java.math.BigDecimal;
import java.util.List;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.LigneConsultation;

/** Conversion entre entités du module consultation et DTOs. */
public final class ConsultationDtoMapper {

    private ConsultationDtoMapper() { }

    public static Acte toActe(ActeCreateRequest request) {
        var acte = new Acte();
        acte.setCode(request.code());
        acte.setLibelle(request.libelle());
        acte.setDescription(request.description());
        acte.setPrixDeBase(request.prixDeBase());
        acte.setDureeEstimeeMin(request.dureeEstimeeMin());
        acte.setActif(request.actif() == null || request.actif());
        return acte;
    }

    public static void apply(ActeUpdateRequest request, Acte acte) {
        acte.setCode(request.code());
        acte.setLibelle(request.libelle());
        acte.setDescription(request.description());
        acte.setPrixDeBase(request.prixDeBase());
        acte.setDureeEstimeeMin(request.dureeEstimeeMin());
        if (request.actif() != null) {
            acte.setActif(request.actif());
        }
    }

    public static ActeDetailsDto toDetails(Acte acte) {
        return new ActeDetailsDto(
                acte.getIdActe(),
                acte.getCode(),
                acte.getLibelle(),
                acte.getDescription(),
                acte.getPrixDeBase(),
                acte.getDureeEstimeeMin(),
                acte.getActif()
        );
    }

    public static ActeSummaryDto toSummary(Acte acte) {
        return new ActeSummaryDto(
                acte.getIdActe(),
                acte.getCode(),
                acte.getLibelle(),
                acte.getPrixDeBase(),
                acte.getActif()
        );
    }

    public static LigneConsultation toLigne(LigneConsultationRequest request) {
        var ligne = new LigneConsultation();
        ligne.setIdActe(request.idActe());
        ligne.setNumDent(request.numDent());
        ligne.setPrixPatient(request.prixPatient());
        ligne.setQuantite(request.quantite() == null || request.quantite() < 1 ? 1 : request.quantite());
        return ligne;
    }

    public static LigneConsultationDto toLigneDto(LigneConsultation ligne) {
        Acte acte = ligne.getActe();
        return new LigneConsultationDto(
                ligne.getIdLigne(),
                ligne.getIdActe(),
                acte != null ? acte.getCode() : null,
                acte != null ? acte.getLibelle() : null,
                ligne.getNumDent(),
                ligne.getPrixPatient(),
                ligne.getQuantite(),
                ligne.getMontantLigne()
        );
    }

    public static ConsultationDetailsDto toDetails(Consultation consultation) {
        List<LigneConsultationDto> lignesDto = consultation.getLignes().stream()
                .map(ConsultationDtoMapper::toLigneDto)
                .toList();
        BigDecimal total = lignesDto.stream()
                .map(LigneConsultationDto::montantLigne)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ConsultationDetailsDto(
                consultation.getIdConsultation(),
                consultation.getIdRdv(),
                consultation.getIdPatient(),
                consultation.getIdMedecin(),
                consultation.getDateConsultation(),
                consultation.getNoteMedecin(),
                consultation.getStatut(),
                lignesDto,
                total
        );
    }

    public static ConsultationSummaryDto toSummary(Consultation consultation) {
        return new ConsultationSummaryDto(
                consultation.getIdConsultation(),
                consultation.getIdPatient(),
                consultation.getIdMedecin(),
                consultation.getDateConsultation(),
                consultation.getStatut(),
                consultation.getLignes().size()
        );
    }
}
