package ma.dentalSoft.dto;

import java.math.BigDecimal;

/** Détail complet d'un acte du catalogue. */
public record ActeDetailsDto(
        Long idActe,
        String code,
        String libelle,
        String description,
        BigDecimal prixDeBase,
        Integer dureeEstimeeMin,
        Boolean actif
) { }
