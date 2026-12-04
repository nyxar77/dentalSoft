package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;
import ma.dentalSoft.repository.jdbc.RowMappers;

/**
 * Repository JDBC/MySQL de la table actes (catalogue des actes dentaires).
 */
public class ActeRepoImpl implements ActeRepo {

    private static final String SELECT_COLUMNS = """
            id_acte, code, libelle, description, prix_de_base, duree_estimee_min, actif
            """;

    private final Connection connection;

    public ActeRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Acte> findAll() {
        return findActes("SELECT " + SELECT_COLUMNS + " FROM actes ORDER BY code");
    }

    @Override
    public Acte findById(Long identity) {
        if (identity == null) return null;
        var list = findActes("SELECT " + SELECT_COLUMNS + " FROM actes WHERE id_acte = ?", identity);
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public Acte findByCode(String code) {
        if (code == null || code.isBlank()) return null;
        var list = findActes("SELECT " + SELECT_COLUMNS + " FROM actes WHERE code = ?", code.trim());
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public List<Acte> findByLibelleLike(String motif) {
        var like = "%" + (motif == null ? "" : motif.trim()) + "%";
        return findActes(
                "SELECT " + SELECT_COLUMNS + " FROM actes WHERE LOWER(libelle) LIKE LOWER(?) ORDER BY libelle",
                like);
    }

    @Override
    public List<Acte> findActifs() {
        return findActes("SELECT " + SELECT_COLUMNS + " FROM actes WHERE actif = TRUE ORDER BY code");
    }

    @Override
    public Acte save(Acte acte) {
        if (acte == null) {
            throw new IllegalArgumentException("L'acte ne peut pas être null");
        }
        PreparedStatement statement = null;
        ResultSet keys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    INSERT INTO actes (code, libelle, description, prix_de_base, duree_estimee_min, actif)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, true,
                    acte.getCode(),
                    acte.getLibelle(),
                    acte.getDescription(),
                    acte.getPrixDeBase(),
                    acte.getDureeEstimeeMin(),
                    acte.getActif() == null || acte.getActif());
            statement.executeUpdate();
            keys = statement.getGeneratedKeys();
            if (keys.next()) {
                acte.setIdActe(keys.getLong(1));
            }
            return acte;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de l'acte " + acte.getCode(), e);
        } finally {
            JdbcUtil.closeResource(keys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Acte acte) {
        if (acte == null || acte.getIdActe() == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    UPDATE actes
                    SET code = ?, libelle = ?, description = ?, prix_de_base = ?,
                        duree_estimee_min = ?, actif = ?
                    WHERE id_acte = ?
                    """, false,
                    acte.getCode(),
                    acte.getLibelle(),
                    acte.getDescription(),
                    acte.getPrixDeBase(),
                    acte.getDureeEstimeeMin(),
                    acte.getActif() == null || acte.getActif(),
                    acte.getIdActe());
            var affected = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Mise à jour de l'acte", affected);
            return affected > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification de l'acte " + acte.getIdActe(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Acte acte) {
        return acte != null && deleteById(acte.getIdActe());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM actes WHERE id_acte = ?", false, identity);
            var affected = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de l'acte", affected);
            return affected > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de l'acte " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Acte> findActes(String sql, Object... parameters) {
        var result = new ArrayList<Acte>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                result.add(RowMappers.toActe(resultSet));
            }
            return result;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des actes", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }
}
