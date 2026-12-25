
package ma.dentalSoft.repository.jdbcMySql;

import ma.dentalSoft.domain.Certificat;
import ma.dentalSoft.repository.api.CertificatRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CertificatRepoImpl implements CertificatRepo {

    private final Connection connection;

    public CertificatRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private Certificat mapRow(ResultSet resultSet) throws SQLException {
        return Certificat.builder()
                .id(resultSet.getInt("id"))
                .date(resultSet.getDate("date").toLocalDate())
                .contenu(resultSet.getString("contenu"))
                .dureeRepos(resultSet.getInt("duree_repos"))
                .idConsultation(resultSet.getInt("id_consultation"))
                .build();
    }

    @Override
    public List<Certificat> findAll() {
        String sql = "SELECT id, date, contenu, duree_repos, id_consultation " +
                "FROM certificats ORDER BY id";

        PreparedStatement statement = null;
        ResultSet resultSet = null;
        List<Certificat> certificats = new ArrayList<>();

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false);
            resultSet = statement.executeQuery();

            while (resultSet.next()) {
                certificats.add(mapRow(resultSet));
            }

            return certificats;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des certificats", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Certificat findById(Integer identity) {
        if (identity == null) return null;

        String sql = "SELECT id, date, contenu, duree_repos, id_consultation " +
                "FROM certificats WHERE id = ?";

        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);
            resultSet = statement.executeQuery();

            if (resultSet.next()) {
                return mapRow(resultSet);
            }

            return null;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche du certificat", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Certificat save(Certificat newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le certificat ne peut pas être null");
        }

        String sql = "INSERT INTO certificats " +
                "(date, contenu, duree_repos, id_consultation) " +
                "VALUES (?, ?, ?, ?)";

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    true,
                    newElement.getDate(),
                    newElement.getContenu(),
                    newElement.getDureeRepos(),
                    newElement.getIdConsultation()
            );

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Insertion certificat", affectedRows);

            if (affectedRows == 0) {
                throw new SQLException("Échec de la création du certificat");
            }

            generatedKeys = statement.getGeneratedKeys();

            if (generatedKeys.next()) {
                newElement.setId(generatedKeys.getInt(1));
            }

            return newElement;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement du certificat", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Certificat newValuesElement) {
        if (newValuesElement == null || newValuesElement.getId() == null) {
            return false;
        }

        String sql = "UPDATE certificats SET date = ?, contenu = ?, " +
                "duree_repos = ?, id_consultation = ? WHERE id = ?";

        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    newValuesElement.getDate(),
                    newValuesElement.getContenu(),
                    newValuesElement.getDureeRepos(),
                    newValuesElement.getIdConsultation(),
                    newValuesElement.getId()
            );

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification certificat", affectedRows);

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du certificat", e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Certificat element) {
        if (element == null) return false;
        return deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Integer identity) {
        if (identity == null) return false;

        String sql = "DELETE FROM certificats WHERE id = ?";
        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression certificat", affectedRows);

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression du certificat", e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}
