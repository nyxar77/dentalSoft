package ma.dentalSoft.dto;

import java.math.BigDecimal;

/** Ligne d'acte à ajouter ou modifier dans une consultation. */
public record LigneConsultationRequest(
        Long idActe,
        Integer numDent,
        BigDecimal prixPatient,
        Integer quantite
) { }
