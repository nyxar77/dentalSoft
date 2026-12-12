package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import ma.dentalSoft.domain.MouvementStock;
import ma.dentalSoft.domain.TypeMouvement;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.MouvementStockRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

public class MouvementStockRepoImpl implements MouvementStockRepo {

    private static final String SELECT_COLUMNS =
            "id, type, quantite, date_mouvement, motif, id_fourniture, id_user";

    private final Connection connection;

    public MouvementStockRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private MouvementStock mapRow(ResultSet resultSet) throws SQLException {
        var date = resultSet.getTimestamp("date_mouvement");
        return new MouvementStock(
                resultSet.getLong("id"),
                TypeMouvement.valueOf(resultSet.getString("type")),
                resultSet.getInt("quantite"),
                date == null ? null : date.toLocalDateTime(),
                resultSet.getString("motif"),
                resultSet.getLong("id_fourniture"),
                resultSet.getLong("id_user")
        );
    }

    private List<MouvementStock> query(String sql, String errorMessage, Object... parameters) {
        var mouvements = new ArrayList<MouvementStock>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                mouvements.add(mapRow(resultSet));
            }
            return mouvements;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(errorMessage, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<MouvementStock> findAll() {
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM mouvements_stock ORDER BY date_mouvement DESC, id DESC",
                "Erreur pendant la lecture des mouvements de stock"
        );
    }

    @Override
    public List<MouvementStock> findByFourniture(Long idFourniture) {
        if (idFourniture == null) {
            return new ArrayList<>();
        }
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM mouvements_stock WHERE id_fourniture = ? "
                        + "ORDER BY date_mouvement DESC, id DESC",
                "Erreur pendant la lecture des mouvements de la fourniture " + idFourniture,
                idFourniture
        );
    }

    @Override
    public MouvementStock save(MouvementStock mouvement) {
        if (mouvement == null) {
            throw new IllegalArgumentException("Le mouvement à enregistrer ne peut pas être null");
        }
        if (mouvement.getDateMouvement() == null) {
            mouvement.setDateMouvement(LocalDateTime.now());
        }

        var sql = "INSERT INTO mouvements_stock "
                + "(type, quantite, date_mouvement, motif, id_fourniture, id_user) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, true,
                    mouvement.getType().name(),
                    mouvement.getQuantite(),
                    Timestamp.valueOf(mouvement.getDateMouvement()),
                    mouvement.getMotif(),
                    mouvement.getIdFourniture(),
                    mouvement.getIdUser()
            );

            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du mouvement de stock", affectedRows);

            if (affectedRows == 0) {
                throw new RepositoryException("Aucun mouvement de stock n'a été ajouté");
            }

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de mouvement");
            }
            mouvement.setId(generatedKeys.getLong(1));
            return mouvement;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement du mouvement de stock", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }
}