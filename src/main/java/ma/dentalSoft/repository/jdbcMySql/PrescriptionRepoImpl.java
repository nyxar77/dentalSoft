
package ma.dentalSoft.repository.jdbcMySql;

import ma.dentalSoft.domain.Prescription;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.PrescriptionRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionRepoImpl implements PrescriptionRepo {

    private static final String SELECT_COLUMNS =
            "id, posologie, id_ordonnance, id_medicament";

    private final Connection connection;

    public PrescriptionRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private Prescription mapRow(ResultSet resultSet)
            throws SQLException {

        return new Prescription(
                resultSet.getInt("id"),
                resultSet.getString("posologie"),
                resultSet.getInt("id_ordonnance"),
                resultSet.getInt("id_medicament")
        );
    }

    @Override
    public List<Prescription> findAll() {

        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM prescriptions ORDER BY id";

        var prescriptions = new ArrayList<Prescription>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false
            );

            resultSet = statement.executeQuery();

            while (resultSet.next()) {
                prescriptions.add(mapRow(resultSet));
            }

            return prescriptions;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture des prescriptions", e
            );
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Prescription findById(Integer identity) {

        if (identity == null) {
            return null;
        }

        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM prescriptions WHERE id = ?";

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
                    "Erreur pendant la recherche de la prescription "
                            + identity, e
            );
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Prescription save(Prescription newElement) {

        if (newElement == null) {
            throw new IllegalArgumentException(
                    "La prescription à enregistrer ne peut pas être null"
            );
        }

        var sql = "INSERT INTO prescriptions "
                + "(posologie, id_ordonnance, id_medicament) "
                + "VALUES (?, ?, ?)";

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    true,
                    newElement.getPosologie(),
                    newElement.getIdOrdonnance(),
                    newElement.getIdMedicament()
            );

            int affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Ajout de la prescription", affectedRows
            );

            if (affectedRows == 0) {
                throw new RepositoryException(
                        "Aucune prescription n'a été ajoutée"
                );
            }

            generatedKeys = statement.getGeneratedKeys();

            if (!generatedKeys.next()) {
                throw new RepositoryException(
                        "MySQL n'a retourné aucun identifiant de prescription"
                );
            }

            newElement.setId(generatedKeys.getInt(1));

            return newElement;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement de la prescription", e
            );
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Prescription newValuesElement) {

        if (newValuesElement == null
                || newValuesElement.getId() == null) {
            return false;
        }

        var sql = "UPDATE prescriptions "
                + "SET posologie = ?, id_ordonnance = ?, "
                + "id_medicament = ? WHERE id = ?";

        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    newValuesElement.getPosologie(),
                    newValuesElement.getIdOrdonnance(),
                    newValuesElement.getIdMedicament(),
                    newValuesElement.getId()
            );

            int affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Modification de la prescription", affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de la prescription "
                            + newValuesElement.getId(), e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Prescription element) {
        return element != null && deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Integer identity) {

        if (identity == null) {
            return false;
        }

        var sql = "DELETE FROM prescriptions WHERE id = ?";

        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false, identity
            );

            int affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Suppression de la prescription", affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression de la prescription "
                            + identity, e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}
