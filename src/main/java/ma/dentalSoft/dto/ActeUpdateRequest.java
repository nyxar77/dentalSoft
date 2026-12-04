package ma.dentalSoft.dto;

import java.math.BigDecimal;

/** Données pour mettre à jour un acte du catalogue. */
public record ActeUpdateRequest(
        Long idActe,
        String code,
        String libelle,
        String description,
        BigDecimal prixDeBase,
        Integer dureeEstimeeMin,
        Boolean actif
) { }
