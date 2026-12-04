package ma.dentalSoft.repository.jdbc;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.StatutFacture;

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
}
