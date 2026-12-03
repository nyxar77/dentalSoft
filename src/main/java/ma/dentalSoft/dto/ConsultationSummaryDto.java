package ma.dentalSoft.dto;

import java.time.LocalDateTime;
import ma.dentalSoft.domain.StatutConsultation;

/** Vue synthétique d'une consultation. */
public record ConsultationSummaryDto(
        Long idConsultation,
        Long idPatient,
        Long idMedecin,
        LocalDateTime dateConsultation,
        StatutConsultation statut,
        int nombreLignes
) { }
