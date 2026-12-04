package ma.dentalSoft.dto;

import java.math.BigDecimal;

/** Données pour créer un acte dans le catalogue. */
public record ActeCreateRequest(
        String code,
        String libelle,
        String description,
        BigDecimal prixDeBase,
        Integer dureeEstimeeMin,
        Boolean actif
) { }
