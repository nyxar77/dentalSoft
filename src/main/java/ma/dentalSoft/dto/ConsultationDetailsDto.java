package ma.dentalSoft.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalSoft.domain.StatutConsultation;

/** Détail complet d'une consultation avec ses lignes. */
public record ConsultationDetailsDto(
        Long idConsultation,
        Long idRdv,
        Long idPatient,
        Long idMedecin,
        LocalDateTime dateConsultation,
        String noteMedecin,
        StatutConsultation statut,
        List<LigneConsultationDto> lignes,
        BigDecimal montantTotal
) { }
