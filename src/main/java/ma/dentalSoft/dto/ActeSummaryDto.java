package ma.dentalSoft.dto;

import java.math.BigDecimal;

/** Vue synthétique d'un acte pour listes et sélecteurs. */
public record ActeSummaryDto(
        Long idActe,
        String code,
        String libelle,
        BigDecimal prixDeBase,
        Boolean actif
) { }
