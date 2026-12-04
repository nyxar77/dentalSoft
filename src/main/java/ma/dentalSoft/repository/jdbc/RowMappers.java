package ma.dentalSoft.repository.jdbc;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import ma.dentalSoft.domain.Admin;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Patient;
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
        return new Patient(
                resultSet.getLong("id_patient"),
                resultSet.getString("nom"),
                resultSet.getInt("age")
        );
    }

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
