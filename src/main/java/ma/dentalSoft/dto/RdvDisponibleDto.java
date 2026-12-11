package ma.dentalSoft.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import ma.dentalSoft.domain.StatutRDV;

/** RDV pouvant démarrer une consultation. */
public record RdvDisponibleDto(
        Long idRdv,
        LocalDate date,
        LocalTime heure,
        String motif,
        StatutRDV statut,
        Long idMedecin,
        Long idDm,
        Long idPatient
) { }
