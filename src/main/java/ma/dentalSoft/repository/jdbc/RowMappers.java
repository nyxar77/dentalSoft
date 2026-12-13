
package ma.dentalSoft.repository.jdbc;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;

import ma.dentalSoft.domain.Admin;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.Secretaire;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.domain.User;

/**
 * Centralise les fonctions qui transforment une ligne SQL en objet métier.
 */
public final class RowMappers {

    private RowMappers() {
    }

    public static Patient toPatient(ResultSet resultSet) throws SQLException {
        return Patient.builder()
                .idPatient(resultSet.getLong("id_p"))
                .nom(resultSet.getString("nom_p"))
                .prenom(resultSet.getString("prenom_p"))
                .age(resultSet.getInt("age"))
                .email(resultSet.getString("email"))
                .tel(resultSet.getString("tel"))
                .photo(resultSet.getString("photo"))
                .build();
    }

    // ---- Module Consultations & Catalogue des Actes ----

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

    // ---- Module Facturation ----

    public static Facture toFacture(ResultSet resultSet) throws SQLException {
        Date sqlDate = resultSet.getDate("date");
        String rawStatut = resultSet.getString("statut");
        return Facture.builder()
                .id(resultSet.getLong("id"))
                .montantTotal(resultSet.getBigDecimal("montant_total"))
                .montantPaye(resultSet.getBigDecimal("montant_paye"))
                .date(sqlDate != null ? sqlDate.toLocalDate() : null)
                .statut(rawStatut != null ? StatutFacture.valueOf(rawStatut) : StatutFacture.NON_PAYEE)
                .idConsultation(resultSet.getLong("id_consultation"))
                .build();
    }

    // ---- Module Utilisateurs ----

    public static User toUser(ResultSet resultSet) throws SQLException {
        Long id = resultSet.getLong("id");
        String nom = resultSet.getString("nom");
        String email = resultSet.getString("email");
        String motDePasse = resultSet.getString("mot_de_passe");
        Role role = Role.valueOf(resultSet.getString("role"));
        String specialite = resultSet.getString("specialite");

        return switch (role) {
            case ADMIN -> new Admin(id, nom, email, motDePasse);
            case MEDECIN -> new Medecin(id, nom, email, motDePasse, specialite);
            case SECRETAIRE -> new Secretaire(id, nom, email, motDePasse);
        };
    }
}
