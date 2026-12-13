
package ma.dentalSoft.repository.jdbcMySql;

import ma.dentalSoft.domain.Ordonnance;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.OrdonnanceRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OrdonnanceRepoImpl implements OrdonnanceRepo {

    private static final String SELECT_COLUMNS =
            "id, date, id_consultation";

    private final Connection connection;

    public OrdonnanceRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private Ordonnance mapRow(ResultSet resultSet)
            throws SQLException {

        return new Ordonnance(
                resultSet.getInt("id"),
                resultSet.getDate("date").toLocalDate(),
                resultSet.getInt("id_consultation")
        );
    }

    @Override
    public List<Ordonnance> findAll() {

        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM ordonnances ORDER BY id";

        var ordonnances = new ArrayList<Ordonnance>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false
            );

            resultSet = statement.executeQuery();

            while (resultSet.next()) {
                ordonnances.add(mapRow(resultSet));
            }

            return ordonnances;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture des ordonnances", e
            );
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Ordonnance findById(Integer identity) {

        if (identity == null) {
            return null;
        }

        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM ordonnances WHERE id = ?";

        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false, identity
            );

            resultSet = statement.executeQuery();

            return resultSet.next() ? mapRow(resultSet) : null;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche de l'ordonnance "
                            + identity, e
            );
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Ordonnance save(Ordonnance newElement) {

        if (newElement == null) {
            throw new IllegalArgumentException(
                    "L'ordonnance à enregistrer ne peut pas être null"
            );
        }

        var sql = "INSERT INTO ordonnances "
                + "(date, id_consultation) VALUES (?, ?)";

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    true,
                    newElement.getDate(),
                    newElement.getIdConsultation()
            );

            int affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Ajout de l'ordonnance", affectedRows
            );

            if (affectedRows == 0) {
                throw new RepositoryException(
                        "Aucune ordonnance n'a été ajoutée"
                );
            }

            generatedKeys = statement.getGeneratedKeys();

            if (!generatedKeys.next()) {
                throw new RepositoryException(
                        "MySQL n'a retourné aucun identifiant d'ordonnance"
                );
            }

            newElement.setId(generatedKeys.getInt(1));

            return newElement;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement de l'ordonnance", e
            );
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Ordonnance newValuesElement) {

        if (newValuesElement == null
                || newValuesElement.getId() == null) {
            return false;
        }

        var sql = "UPDATE ordonnances "
                + "SET date = ?, id_consultation = ? "
                + "WHERE id = ?";

        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    newValuesElement.getDate(),
                    newValuesElement.getIdConsultation(),
                    newValuesElement.getId()
            );

            int affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Modification de l'ordonnance", affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de l'ordonnance "
                            + newValuesElement.getId(), e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Ordonnance element) {
        return element != null && deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Integer identity) {

        if (identity == null) {
            return false;
        }

        var sql = "DELETE FROM ordonnances WHERE id = ?";

        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false, identity
            );

            int affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Suppression de l'ordonnance", affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression de l'ordonnance "
                            + identity, e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}
