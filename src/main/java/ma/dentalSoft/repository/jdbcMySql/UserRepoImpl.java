package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;
import ma.dentalSoft.repository.jdbc.RowMappers;

/**
 * Implémentation JDBC/MySQL complète du repository des utilisateurs.
 */
public final class UserRepoImpl implements UserRepo {

    private static final String SELECT_COLUMNS = "id, nom, email, mot_de_passe, role, specialite";

    private final Connection connection;

    public UserRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<User> findAll() {
        var sql = "SELECT " + SELECT_COLUMNS + " FROM users ORDER BY id";
        var users = new ArrayList<User>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                users.add(RowMappers.toUser(resultSet));
            }
            return users;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des utilisateurs", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public User findById(Long identity) {
        if (identity == null) {
            return null;
        }

        var sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE id = ?";
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);
            resultSet = statement.executeQuery();
            return resultSet.next() ? RowMappers.toUser(resultSet) : null;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la recherche de l'utilisateur " + identity, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        var sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?)";
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, email.trim());
            resultSet = statement.executeQuery();
            return resultSet.next() ? Optional.of(RowMappers.toUser(resultSet)) : Optional.empty();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la recherche de l'utilisateur par email", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean existsByEmailAndIdNot(String email, Long excludedId) {
        if (email == null || email.isBlank()) {
            return false;
        }
        var sql = excludedId == null
                ? "SELECT 1 FROM users WHERE LOWER(email) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM users WHERE LOWER(email) = LOWER(?) AND id <> ? LIMIT 1";
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = excludedId == null
                    ? JdbcUtil.prepareStatement(connection, sql, false, email.trim())
                    : JdbcUtil.prepareStatement(connection, sql, false, email.trim(), excludedId);
            resultSet = statement.executeQuery();
            return resultSet.next();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la vérification d'unicité de l'email", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<User> findByRole(Role role) {
        if (role == null) {
            return findAll();
        }

        var sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE role = ? ORDER BY id";
        var users = new ArrayList<User>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, role.name());
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                users.add(RowMappers.toUser(resultSet));
            }
            return users;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le filtrage des utilisateurs par rôle " + role, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<User> search(String query, Role roleFilter) {
        boolean hasQuery = query != null && !query.isBlank();
        boolean hasRole = roleFilter != null;

        if (!hasQuery && !hasRole) {
            return findAll();
        }

        var sql = new StringBuilder("SELECT ").append(SELECT_COLUMNS).append(" FROM users WHERE 1=1");
        var params = new ArrayList<Object>();

        if (hasRole) {
            sql.append(" AND role = ?");
            params.add(roleFilter.name());
        }
        if (hasQuery) {
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            sql.append(" AND (LOWER(nom) LIKE ? OR LOWER(email) LIKE ? OR LOWER(COALESCE(specialite, '')) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY id");

        var users = new ArrayList<User>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql.toString(), false, params.toArray());
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                users.add(RowMappers.toUser(resultSet));
            }
            return users;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la recherche d'utilisateurs", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public User save(User newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("L'utilisateur à enregistrer ne peut pas être null");
        }

        var sql = "INSERT INTO users (nom, email, mot_de_passe, role, specialite) VALUES (?, ?, ?, ?, ?)";
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        String specialite = (newElement instanceof Medecin medecin) ? medecin.getSpecialite() : null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    true,
                    newElement.getNom(),
                    newElement.getEmail(),
                    newElement.getMotDePasse(),
                    newElement.getRole().name(),
                    specialite
            );
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Création d'un utilisateur", affectedRows);

            if (affectedRows == 0) {
                throw new RepositoryException("Aucun utilisateur n'a été créé");
            }

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant utilisateur");
            }
            newElement.setId(generatedKeys.getLong(1));
            return newElement;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de l'utilisateur", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(User newValuesElement) {
        if (newValuesElement == null || newValuesElement.getId() == null) {
            return false;
        }

        var sql = "UPDATE users SET nom = ?, email = ?, mot_de_passe = ?, role = ?, specialite = ? "
                + "WHERE id = ?";
        PreparedStatement statement = null;
        String specialite = (newValuesElement instanceof Medecin medecin) ? medecin.getSpecialite() : null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    newValuesElement.getNom(),
                    newValuesElement.getEmail(),
                    newValuesElement.getMotDePasse(),
                    newValuesElement.getRole().name(),
                    specialite,
                    newValuesElement.getId()
            );
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de l'utilisateur", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de l'utilisateur " + newValuesElement.getId(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean updatePassword(Long userId, String encodedPassword) {
        if (userId == null || encodedPassword == null || encodedPassword.isBlank()) {
            return false;
        }

        var sql = "UPDATE users SET mot_de_passe = ? WHERE id = ?";
        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, encodedPassword, userId);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du mot de passe utilisateur", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du mot de passe de l'utilisateur " + userId, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean updateRole(Long userId, Role newRole, String specialite) {
        if (userId == null || newRole == null) {
            return false;
        }

        var sql = "UPDATE users SET role = ?, specialite = ? WHERE id = ?";
        PreparedStatement statement = null;
        String effectiveSpecialite = (newRole == Role.MEDECIN) ? specialite : null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, newRole.name(), effectiveSpecialite, userId);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du rôle utilisateur", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du rôle de l'utilisateur " + userId, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public long countByRole(Role role) {
        if (role == null) {
            return 0L;
        }

        var sql = "SELECT COUNT(*) FROM users WHERE role = ?";
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, role.name());
            resultSet = statement.executeQuery();
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le comptage des utilisateurs par rôle " + role, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(User element) {
        return element != null && deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }

        var sql = "DELETE FROM users WHERE id = ?";
        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de l'utilisateur", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de l'utilisateur " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}
