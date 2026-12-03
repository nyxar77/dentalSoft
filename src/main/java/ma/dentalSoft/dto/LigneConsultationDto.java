package ma.dentalSoft.dto;

import java.math.BigDecimal;

/** Ligne d'acte d'une consultation. */
public record LigneConsultationDto(
        Long idLigne,
        Long idActe,
        String codeActe,
        String libelleActe,
        Integer numDent,
        BigDecimal prixPatient,
        Integer quantite,
        BigDecimal montantLigne
) { }
