package ma.dentalSoft.dto;

/** Démarrage d'une consultation (éventuellement depuis un RDV). */
public record ConsultationStartRequest(
        Long idRdv,
        Long idPatient,
        Long idMedecin,
        String noteMedecin
) { }
