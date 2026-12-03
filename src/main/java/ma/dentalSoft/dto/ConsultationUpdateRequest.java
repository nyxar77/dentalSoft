package ma.dentalSoft.dto;

import java.util.List;

/** Mise à jour d'une consultation en cours (note + lignes). */
public record ConsultationUpdateRequest(
        Long idConsultation,
        String noteMedecin,
        List<LigneConsultationRequest> lignes
) { }
