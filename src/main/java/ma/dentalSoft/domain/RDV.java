package ma.dentalSoft.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Rendez-vous patient (table rdv).
 * idPatient est renseigné en lecture via jointure dossier_medical (non persisté sur rdv).
 */
@Data
@NoArgsConstructor
public class RDV {

    private Long idRdv;
    private LocalDate date;
    private LocalTime heure;
    private String motif;
    private StatutRDV statut = StatutRDV.PLANIFIE;
    private Long idSecretaire;
    private Long idMedecin;
    private Long idDm;

    /** Résolu depuis dossier_medical — utile pour démarrer une consultation. */
    private Long idPatient;
}
