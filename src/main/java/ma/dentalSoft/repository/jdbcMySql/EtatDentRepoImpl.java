package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.dentalSoft.domain.EtatDent;
import ma.dentalSoft.domain.StatutDent;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.EtatDentRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

public class EtatDentRepoImpl implements EtatDentRepo {

    private static final String SELECT_COLUMNS = "id, num_dent, statut, remarque, date_maj, id_dm";

    private final Connection connection;

    public EtatDentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private EtatDent mapRow(ResultSet resultSet) throws SQLException {
        var date = resultSet.getTimestamp("date_maj");
        return new EtatDent(
                resultSet.getLong("id"),
                resultSet.getInt("num_dent"),
                StatutDent.valueOf(resultSet.getString("statut")),
                resultSet.getString("remarque"),
                date == null ? null : date.toLocalDateTime(),
                resultSet.getLong("id_dm")
        );
    }

    private List<EtatDent> query(String sql, String errorMessage, Object... parameters) {
        var etats = new ArrayList<EtatDent>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                etats.add(mapRow(resultSet));
            }
            return etats;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(errorMessage, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<EtatDent> findByDossier(Long idDm) {
        if (idDm == null) {
            return new ArrayList<>();
        }
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM etat_dents WHERE id_dm = ? ORDER BY num_dent",
                "Erreur pendant la lecture de l'odontogramme du dossier " + idDm,
                idDm
        );
    }

    @Override
    public EtatDent findByDossierAndDent(Long idDm, Integer numDent) {
        if (idDm == null || numDent == null) {
            return null;
        }
        var result = query(
                "SELECT " + SELECT_COLUMNS + " FROM etat_dents WHERE id_dm = ? AND num_dent = ?",
                "Erreur pendant la lecture de la dent " + numDent,
                idDm, numDent
        );
        return result.isEmpty() ? null : result.get(0);
    }

    @Override
    public EtatDent saveOrUpdate(EtatDent etatDent) {
        if (etatDent == null) {
            throw new IllegalArgumentException("L'état de la dent ne peut pas être null");
        }

        // VALUES() est accepté par MySQL et MariaDB (XAMPP).
        var sql = "INSERT INTO etat_dents (id_dm, num_dent, statut, remarque) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE statut = VALUES(statut), remarque = VALUES(remarque), "
                + "date_maj = CURRENT_TIMESTAMP";

        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false,
                    etatDent.getIdDm(),
                    etatDent.getNumDent(),
                    etatDent.getStatut().name(),
                    etatDent.getRemarque()
            );
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Enregistrement de l'état de la dent", affectedRows);
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement de la dent " + etatDent.getNumDent(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }

        var saved = findByDossierAndDent(etatDent.getIdDm(), etatDent.getNumDent());
        if (saved == null) {
            throw new RepositoryException("L'état de la dent n'a pas pu être relu après enregistrement");
        }
        return saved;
    }

    @Override
    public boolean deleteByDossierAndDent(Long idDm, Integer numDent) {
        if (idDm == null || numDent == null) {
            return false;
        }
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM etat_dents WHERE id_dm = ? AND num_dent = ?", false, idDm, numDent);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de l'état de la dent", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de la dent " + numDent, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}