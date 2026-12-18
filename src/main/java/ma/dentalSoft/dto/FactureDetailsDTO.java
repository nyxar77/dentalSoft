package ma.dentalSoft.dto;

import java.util.List;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.Patient;

/**
 * Vue enrichie d'une facture avec sa consultation, son patient et le détail des actes réalisés.
 * Utilisée pour l'affichage détaillé Swing et l'export PDF de la facture.
 */
public record FactureDetailsDTO(
        Facture facture,
        Consultation consultation,
        Patient patient,
        List<LigneConsultation> lignes
) {

    public FactureDetailsDTO {
        lignes = lignes == null ? List.of() : List.copyOf(lignes);
    }
}
