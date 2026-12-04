package ma.dentalSoft.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Consultation dentaire réalisée par un médecin pour un patient.
 * Peut être démarrée à partir d'un rendez-vous (idRdv).
 */
@Data
@NoArgsConstructor
public class Consultation {

    private Long idConsultation;
    private Long idRdv;
    private Long idPatient;
    private Long idMedecin;
    private LocalDateTime dateConsultation;
    private String noteMedecin;
    private StatutConsultation statut = StatutConsultation.EN_COURS;

    private final List<LigneConsultation> lignes = new ArrayList<>();

    public Consultation(Long idPatient, Long idMedecin) {
        this.idPatient = idPatient;
        this.idMedecin = idMedecin;
        this.dateConsultation = LocalDateTime.now();
        this.statut = StatutConsultation.EN_COURS;
    }

    public List<LigneConsultation> getLignes() {
        return Collections.unmodifiableList(lignes);
    }

    public void ajouterLigne(LigneConsultation ligne) {
        if (ligne == null) {
            throw new IllegalArgumentException("La ligne de consultation ne peut pas être null");
        }
        ligne.setIdConsultation(this.idConsultation);
        lignes.add(ligne);
    }

    public void chargerLignes(List<LigneConsultation> nouvellesLignes) {
        lignes.clear();
        if (nouvellesLignes != null) {
            nouvellesLignes.forEach(this::ajouterLigne);
        }
    }

    public void clearLignes() {
        lignes.clear();
    }
}
