package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ma.dentalSoft.domain.DocumentMedical;
import ma.dentalSoft.domain.TypeDocument;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.DocumentMedicalRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

public class DocumentMedicalRepoImpl implements DocumentMedicalRepo {

    private static final String SELECT_COLUMNS =
            "id, titre, type, date_ajout, chemin_fichier, description, id_dm";

    private final Connection connection;

    public DocumentMedicalRepoImpl(Connection connection) {
        this.connection = connection;
    }

    private DocumentMedical mapRow(ResultSet resultSet) throws SQLException {
        var date = resultSet.getTimestamp("date_ajout");
        return new DocumentMedical(
                resultSet.getLong("id"),
                resultSet.getString("titre"),
                TypeDocument.valueOf(resultSet.getString("type")),
                date == null ? null : date.toLocalDateTime(),
                resultSet.getString("chemin_fichier"),
                resultSet.getString("description"),
                resultSet.getLong("id_dm")
        );
    }

    private List<DocumentMedical> query(String sql, String errorMessage, Object... parameters) {
        var documents = new ArrayList<DocumentMedical>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                documents.add(mapRow(resultSet));
            }
            return documents;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(errorMessage, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<DocumentMedical> findAll() {
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM documents_medicaux ORDER BY date_ajout DESC, id DESC",
                "Erreur pendant la lecture des documents médicaux"
        );
    }

    @Override
    public DocumentMedical findById(Long identity) {
        if (identity == null) {
            return null;
        }
        var result = query(
                "SELECT " + SELECT_COLUMNS + " FROM documents_medicaux WHERE id = ?",
                "Erreur pendant la recherche du document " + identity,
                identity
        );
        return result.isEmpty() ? null : result.get(0);
    }

    @Override
    public List<DocumentMedical> findByDossier(Long idDm) {
        if (idDm == null) {
            return new ArrayList<>();
        }
        return query(
                "SELECT " + SELECT_COLUMNS + " FROM documents_medicaux WHERE id_dm = ? "
                        + "ORDER BY date_ajout DESC, id DESC",
                "Erreur pendant la lecture des documents du dossier " + idDm,
                idDm
        );
    }

    @Override
    public List<DocumentMedical> search(Long idDm, String motCle, TypeDocument type) {
        if (idDm == null) {
            return new ArrayList<>();
        }
        var sql = new StringBuilder("SELECT " + SELECT_COLUMNS + " FROM documents_medicaux WHERE id_dm = ?");
        var parameters = new ArrayList<Object>();
        parameters.add(idDm);

        if (type != null) {
            sql.append(" AND type = ?");
            parameters.add(type.name());
        }
        if (motCle != null && !motCle.isBlank()) {
            sql.append(" AND (LOWER(titre) LIKE LOWER(?) OR LOWER(COALESCE(description, '')) LIKE LOWER(?))");
            var like = "%" + motCle.trim() + "%";
            parameters.add(like);
            parameters.add(like);
        }
        sql.append(" ORDER BY date_ajout DESC, id DESC");

        return query(sql.toString(), "Erreur pendant la recherche de documents", parameters.toArray());
    }

    @Override
    public DocumentMedical save(DocumentMedical newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le document à enregistrer ne peut pas être null");
        }

        var sql = "INSERT INTO documents_medicaux (titre, type, chemin_fichier, description, id_dm) "
                + "VALUES (?, ?, ?, ?, ?)";

        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, sql, true,
                    newElement.getTitre(),
                    newElement.getType().name(),
                    newElement.getCheminFichier(),
                    newElement.getDescription(),
                    newElement.getIdDm()
            );

            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du document médical", affectedRows);

            if (affectedRows == 0) {
                throw new RepositoryException("Aucun document n'a été ajouté");
            }

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de document");
            }
            newElement.setId(generatedKeys.getLong(1));
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement du document", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }

        // Relecture pour récupérer date_ajout (valeur par défaut de la base)
        var saved = findById(newElement.getId());
        return saved != null ? saved : newElement;
    }

    /** Seuls le titre, le type et la description sont modifiables (le fichier et le dossier ne changent pas). */
    @Override
    public boolean update(DocumentMedical newValuesElement) {
        if (newValuesElement == null || newValuesElement.getId() == null) {
            return false;
        }

        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    "UPDATE documents_medicaux SET titre = ?, type = ?, description = ? WHERE id = ?",
                    false,
                    newValuesElement.getTitre(),
                    newValuesElement.getType().name(),
                    newValuesElement.getDescription(),
                    newValuesElement.getId()
            );
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du document médical", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du document " + newValuesElement.getId(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(DocumentMedical element) {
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
                    connection, "DELETE FROM documents_medicaux WHERE id = ?", false, identity);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression du document médical", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression du document " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}