
package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.dentalSoft.domain.Medicament;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.MedicamentRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;


public class MedicamentRepoImpl implements MedicamentRepo {

    private static final String SELECT_COLUMNS =
            "id, nom, fournisseur, prix_estime";

    private final Connection connection;

    public MedicamentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private Medicament mapRow(ResultSet resultSet) throws SQLException {
        return new Medicament(
                resultSet.getInt("id"),
                resultSet.getString("nom"),
                resultSet.getString("fournisseur"),
                resultSet.getBigDecimal("prix_estime")
        );
    }

    @Override
    public List<Medicament> findAll() {
        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM medicaments ORDER BY id";

        var medicaments = new ArrayList<Medicament>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false
            );

            resultSet = statement.executeQuery();

            while (resultSet.next()) {
                medicaments.add(mapRow(resultSet));
            }

            return medicaments;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture des medicaments", e
            );
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Medicament findById(Integer identity) {
        if (identity == null) {
            return null;
        }

        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM medicaments WHERE id = ?";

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
                    "Erreur pendant la recherche du medicament " + identity, e
            );
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Medicament save(Medicament newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException(
                    "Le medicament a enregistrer ne peut pas etre null"
            );
        }

        var sql = "INSERT INTO medicaments "
                + "(nom, fournisseur, prix_estime) VALUES (?, ?, ?)";

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    true,
                    newElement.getNom(),
                    newElement.getFournisseur(),
                    newElement.getPrixEstime()
            );

            var affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Ajout du medicament", affectedRows
            );

            if (affectedRows == 0) {
                throw new RepositoryException(
                        "Aucun medicament n'a ete ajoute"
                );
            }

            generatedKeys = statement.getGeneratedKeys();

            if (!generatedKeys.next()) {
                throw new RepositoryException(
                        "MySQL n'a retourne aucun identifiant medicament"
                );
            }

            newElement.setId(generatedKeys.getInt(1));

            return newElement;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement du medicament", e
            );
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Medicament newValuesElement) {
        if (newValuesElement == null
                || newValuesElement.getId() == null) {
            return false;
        }

        var sql = "UPDATE medicaments "
                + "SET nom = ?, fournisseur = ?, prix_estime = ? "
                + "WHERE id = ?";

        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    newValuesElement.getNom(),
                    newValuesElement.getFournisseur(),
                    newValuesElement.getPrixEstime(),
                    newValuesElement.getId()
            );

            var affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Modification du medicament", affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du medicament "
                            + newValuesElement.getId(), e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Medicament element) {
        return element != null && deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Integer identity) {
        if (identity == null) {
            return false;
        }

        var sql = "DELETE FROM medicaments WHERE id = ?";

        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false, identity
            );

            var affectedRows = statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Suppression du medicament", affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression du medicament " + identity, e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<Medicament> findByNomLike(String mc) {
        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM medicaments "
                + "WHERE LOWER(nom) LIKE LOWER(?) ORDER BY nom";

        var medicaments = new ArrayList<Medicament>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    "%" + (mc == null ? "" : mc.trim()) + "%"
            );

            resultSet = statement.executeQuery();

            while (resultSet.next()) {
                medicaments.add(mapRow(resultSet));
            }

            return medicaments;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche des medicaments par nom", e
            );
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }
}
