package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.RDVRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

/**
 * Repository JDBC/MySQL de la table rdv.
 * Adapté du module Personne 4 + requêtes utiles au démarrage de consultation.
 */
public class RDVRepoImpl implements RDVRepo {

    private static final String SELECT_COLUMNS =
            "id_rdv, date, heure, motif, statut, id_secretaire, id_medecin, id_dm";

    private final Connection connection;

    public RDVRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<RDV> findAll() {
        return queryList(
                "SELECT " + SELECT_COLUMNS + " FROM rdv ORDER BY date, heure");
    }

    @Override
    public RDV findById(Long identity) {
        if (identity == null) {
            return null;
        }
        var list = queryList(
                "SELECT " + SELECT_COLUMNS + " FROM rdv WHERE id_rdv = ?", identity);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<RDV> findByMedecin(Long idMedecin) {
        if (idMedecin == null) {
            return List.of();
        }
        return queryList(
                "SELECT " + SELECT_COLUMNS
                        + " FROM rdv WHERE id_medecin = ? ORDER BY date, heure",
                idMedecin);
    }

    @Override
    public List<RDV> findDisponiblesPourConsultation(Long idMedecin, LocalDate dateMaxInclusive) {
        StringBuilder sql = new StringBuilder("""
                SELECT r.id_rdv, r.date, r.heure, r.motif, r.statut,
                       r.id_secretaire, r.id_medecin, r.id_dm,
                       dm.id_patient AS id_patient
                FROM rdv r
                INNER JOIN dossier_medical dm ON dm.id_dm = r.id_dm
                WHERE r.statut IN ('PLANIFIE', 'CONFIRME')
                  AND r.id_rdv NOT IN (
                      SELECT c.id_rdv FROM consultations c WHERE c.id_rdv IS NOT NULL
                  )
                """);
        List<Object> params = new ArrayList<>();
        if (idMedecin != null) {
            sql.append(" AND r.id_medecin = ?");
            params.add(idMedecin);
        }
        if (dateMaxInclusive != null) {
            sql.append(" AND r.date <= ?");
            params.add(Date.valueOf(dateMaxInclusive));
        }
        sql.append(" ORDER BY r.date, r.heure");

        List<RDV> result = new ArrayList<>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql.toString(), false, params.toArray());
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                RDV rdv = mapResultSet(resultSet);
                long idPatient = resultSet.getLong("id_patient");
                if (!resultSet.wasNull()) {
                    rdv.setIdPatient(idPatient);
                }
                result.add(rdv);
            }
            return result;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche des RDV disponibles pour consultation", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public RDV save(RDV newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le rendez-vous à enregistrer ne peut pas être null");
        }

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    """
                    INSERT INTO rdv
                        (date, heure, motif, statut, id_secretaire, id_medecin, id_dm)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    true,
                    newElement.getDate() == null ? null : Date.valueOf(newElement.getDate()),
                    newElement.getHeure() == null ? null : Time.valueOf(newElement.getHeure()),
                    newElement.getMotif(),
                    newElement.getStatut() == null
                            ? StatutRDV.PLANIFIE.name()
                            : newElement.getStatut().name(),
                    newElement.getIdSecretaire(),
                    newElement.getIdMedecin(),
                    newElement.getIdDm());

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du rendez-vous", affectedRows);
            if (affectedRows == 0) {
                throw new RepositoryException("Aucun rendez-vous n'a été ajouté");
            }

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de rendez-vous");
            }
            newElement.setIdRdv(generatedKeys.getLong(1));
            if (newElement.getStatut() == null) {
                newElement.setStatut(StatutRDV.PLANIFIE);
            }
            return newElement;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement du rendez-vous", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(RDV newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdRdv() == null) {
            return false;
        }

        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    """
                    UPDATE rdv SET
                        date = ?, heure = ?, motif = ?, statut = ?,
                        id_secretaire = ?, id_medecin = ?, id_dm = ?
                    WHERE id_rdv = ?
                    """,
                    false,
                    newValuesElement.getDate() == null
                            ? null
                            : Date.valueOf(newValuesElement.getDate()),
                    newValuesElement.getHeure() == null
                            ? null
                            : Time.valueOf(newValuesElement.getHeure()),
                    newValuesElement.getMotif(),
                    newValuesElement.getStatut() == null
                            ? null
                            : newValuesElement.getStatut().name(),
                    newValuesElement.getIdSecretaire(),
                    newValuesElement.getIdMedecin(),
                    newValuesElement.getIdDm(),
                    newValuesElement.getIdRdv());

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du rendez-vous", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du rendez-vous " + newValuesElement.getIdRdv(),
                    e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(RDV element) {
        return element != null && deleteById(element.getIdRdv());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM rdv WHERE id_rdv = ?", false, identity);
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression du rendez-vous", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression du rendez-vous " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean updateStatut(Long idRdv, StatutRDV nouveauStatut) {
        if (idRdv == null || nouveauStatut == null) {
            return false;
        }
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    "UPDATE rdv SET statut = ? WHERE id_rdv = ?",
                    false,
                    nouveauStatut.name(),
                    idRdv);
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du statut du rendez-vous", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du statut du rendez-vous " + idRdv, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<RDV> queryList(String sql, Object... parameters) {
        List<RDV> rendezVous = new ArrayList<>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                rendezVous.add(mapResultSet(resultSet));
            }
            return rendezVous;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des rendez-vous", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private RDV mapResultSet(ResultSet resultSet) throws SQLException {
        RDV rdv = new RDV();
        rdv.setIdRdv(resultSet.getLong("id_rdv"));
        Date date = resultSet.getDate("date");
        if (date != null) {
            rdv.setDate(date.toLocalDate());
        }
        Time heure = resultSet.getTime("heure");
        if (heure != null) {
            rdv.setHeure(heure.toLocalTime());
        }
        rdv.setMotif(resultSet.getString("motif"));
        String statut = resultSet.getString("statut");
        if (statut != null) {
            rdv.setStatut(StatutRDV.valueOf(statut));
        }
        rdv.setIdSecretaire(resultSet.getLong("id_secretaire"));
        rdv.setIdMedecin(resultSet.getLong("id_medecin"));
        rdv.setIdDm(resultSet.getLong("id_dm"));
        return rdv;
    }
}
