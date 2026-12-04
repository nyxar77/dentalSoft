package ma.dentalSoft.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO de création d'une facture à partir d'une consultation.
 */
public record FactureCreateDTO(
        Long idConsultation,
        BigDecimal montantTotal,
        LocalDate date
) {
}
