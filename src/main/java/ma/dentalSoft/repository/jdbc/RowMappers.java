package ma.dentalSoft.repository.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.StatutConsultation;

/**
 * Centralise les fonctions qui transforment une ligne SQL en objet métier.
 */
public final class RowMappers {

    private RowMappers() {
    }

    public static Patient toPatient(ResultSet resultSet) throws SQLException {
        return new Patient(
                resultSet.getLong("id_patient"),
                resultSet.getString("nom"),
                resultSet.getInt("age")
        );
    }

    // ---- Module Consultations & Catalogue des Actes (Personne 5) ----

    public static Acte toActe(ResultSet resultSet) throws SQLException {
        var acte = new Acte();
        acte.setIdActe(resultSet.getLong("id_acte"));
        acte.setCode(resultSet.getString("code"));
        acte.setLibelle(resultSet.getString("libelle"));
        acte.setDescription(resultSet.getString("description"));
        acte.setPrixDeBase(resultSet.getBigDecimal("prix_de_base"));
        acte.setDureeEstimeeMin(resultSet.getObject("duree_estimee_min", Integer.class));
        acte.setActif(resultSet.getObject("actif", Boolean.class));
        return acte;
    }

    public static Consultation toConsultation(ResultSet resultSet) throws SQLException {
        var consultation = new Consultation();
        consultation.setIdConsultation(resultSet.getLong("id_consultation"));
        var idRdv = resultSet.getObject("id_rdv", Long.class);
        consultation.setIdRdv(idRdv);
        consultation.setIdPatient(resultSet.getLong("id_patient"));
        consultation.setIdMedecin(resultSet.getLong("id_medecin"));
        var date = resultSet.getTimestamp("date_consultation");
        consultation.setDateConsultation(date == null ? null : date.toLocalDateTime());
        consultation.setNoteMedecin(resultSet.getString("note_medecin"));
        var statut = resultSet.getString("statut");
        consultation.setStatut(statut == null ? null : StatutConsultation.valueOf(statut));
        return consultation;
    }

    public static LigneConsultation toLigneConsultation(ResultSet resultSet) throws SQLException {
        var ligne = new LigneConsultation();
        ligne.setIdLigne(resultSet.getLong("id_ligne"));
        ligne.setIdConsultation(resultSet.getLong("id_consultation"));
        ligne.setIdActe(resultSet.getLong("id_acte"));
        ligne.setNumDent(resultSet.getObject("num_dent", Integer.class));
        ligne.setPrixPatient(resultSet.getBigDecimal("prix_patient"));
        ligne.setQuantite(resultSet.getObject("quantite", Integer.class));
        return ligne;
    }
}
