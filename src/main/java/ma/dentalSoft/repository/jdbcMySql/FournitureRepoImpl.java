package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.dentalSoft.domain.CategorieFourniture;
import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.FournitureRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

public class FournitureRepoImpl implements FournitureRepo {

    private static final String SELECT_COLUMNS =
            "id, nom, categorie, quantite_stock, seuil_alerte, fournisseur, prix_unitaire";

    private final Connection connection;

    public FournitureRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private Fourniture mapRow(ResultSet resultSet) throws SQLException {
        var categorie = resultSet.getString("categorie");
        return new Fourniture(
                resultSet.getLong("id"),
                resultSet.getString("nom"),
                categorie == null ? null : CategorieFourniture.valueOf(categorie),
                resultSet.getInt("quantite_stock"),
                resultSet.getInt("seuil_alerte"),
                resultSet.getString("fournisseur"),
                resultSet.getBigDecimal("prix_unitaire")
        );
    }

    private List<Fourniture> query(String sql, String errorMessage, Object... parameters) {
        var fournitures = new ArrayList<Fourniture>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                fournitures.add(mapRow(resultSet));
            }
            return fournitures;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(errorMessage, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<Fourniture> findAll() {
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM fournitures ORDER BY nom",
                "Erreur pendant la lecture des fournitures"
        );
    }

    @Override
    public Fourniture findById(Long identity) {
        if (identity == null) {
            return null;
        }
        var result = query(
                "SELECT " + SELECT_COLUMNS + " FROM fournitures WHERE id = ?",
                "Erreur pendant la recherche de la fourniture " + identity,
                identity
        );
        return result.isEmpty() ? null : result.get(0);
    }

    @Override
    public Fourniture save(Fourniture newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("La fourniture à enregistrer ne peut pas être null");
        }

        var sql = "INSERT INTO fournitures "
                + "(nom, categorie, quantite_stock, seuil_alerte, fournisseur, prix_unitaire) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, true,
                    newElement.getNom(),
                    newElement.getCategorie().name(),
                    newElement.getQuantiteStock(),
                    newElement.getSeuilAlerte(),
                    newElement.getFournisseur(),
                    newElement.getPrixUnitaire()
            );

            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de la fourniture", affectedRows);

            if (affectedRows == 0) {
                throw new RepositoryException("Aucune fourniture n'a été ajoutée");
            }

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de fourniture");
            }
            newElement.setId(generatedKeys.getLong(1));
            return newElement;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de la fourniture", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Fourniture newValuesElement) {
        if (newValuesElement == null || newValuesElement.getId() == null) {
            return false;
        }

        var sql = "UPDATE fournitures SET nom = ?, categorie = ?, quantite_stock = ?, "
                + "seuil_alerte = ?, fournisseur = ?, prix_unitaire = ? WHERE id = ?";

        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, false,
                    newValuesElement.getNom(),
                    newValuesElement.getCategorie().name(),
                    newValuesElement.getQuantiteStock(),
                    newValuesElement.getSeuilAlerte(),
                    newValuesElement.getFournisseur(),
                    newValuesElement.getPrixUnitaire(),
                    newValuesElement.getId()
            );

            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de la fourniture", affectedRows);
            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de la fourniture " + newValuesElement.getId(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Fourniture element) {
        return element != null && deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }

        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM fournitures WHERE id = ?", false, identity);

            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de la fourniture", affectedRows);
            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression de la fourniture " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<Fourniture> findByNomLike(String mc) {
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM fournitures "
                        + "WHERE LOWER(nom) LIKE LOWER(?) ORDER BY nom",
                "Erreur pendant la recherche des fournitures par nom",
                "%" + (mc == null ? "" : mc.trim()) + "%"
        );
    }

    @Override
    public List<Fourniture> findByCategorie(CategorieFourniture categorie) {
        if (categorie == null) {
            return new ArrayList<>();
        }
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM fournitures WHERE categorie = ? ORDER BY nom",
                "Erreur pendant la recherche des fournitures par catégorie",
                categorie.name()
        );
    }

    @Override
    public List<Fourniture> findStockBas() {
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM fournitures "
                        + "WHERE quantite_stock <= seuil_alerte ORDER BY nom",
                "Erreur pendant la recherche des fournitures en stock bas"
        );
    }
}