package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;
import ma.dentalSoft.repository.jdbc.RowMappers;

/**
 * Repository JDBC/MySQL de la table ligne_consultations.
 */
public class LigneConsultationRepoImpl implements LigneConsultationRepo {

    private static final String SELECT_COLUMNS = """
            id_ligne, id_consultation, id_acte, num_dent, prix_patient, quantite
            """;

    private final Connection connection;
    private final ActeRepo acteRepo;

    public LigneConsultationRepoImpl(Connection connection) {
        this.connection = connection;
        this.acteRepo = new ActeRepoImpl(connection);
    }

    public LigneConsultationRepoImpl(Connection connection, ActeRepo acteRepo) {
        this.connection = connection;
        this.acteRepo = acteRepo;
    }

    @Override
    public List<LigneConsultation> findAll() {
        return findLignes("SELECT " + SELECT_COLUMNS + " FROM ligne_consultations ORDER BY id_ligne");
    }

    @Override
    public LigneConsultation findById(Long identity) {
        if (identity == null) return null;
        var list = findLignes(
                "SELECT " + SELECT_COLUMNS + " FROM ligne_consultations WHERE id_ligne = ?", identity);
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public List<LigneConsultation> findByConsultation(Long idConsultation) {
        if (idConsultation == null) return List.of();
        return findLignes(
                "SELECT " + SELECT_COLUMNS
                        + " FROM ligne_consultations WHERE id_consultation = ? ORDER BY id_ligne",
                idConsultation);
    }

    @Override
    public LigneConsultation save(LigneConsultation ligne) {
        if (ligne == null) {
            throw new IllegalArgumentException("La ligne de consultation ne peut pas être null");
        }
        PreparedStatement statement = null;
        ResultSet keys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    INSERT INTO ligne_consultations
                        (id_consultation, id_acte, num_dent, prix_patient, quantite)
                    VALUES (?, ?, ?, ?, ?)
                    """, true,
                    ligne.getIdConsultation(),
                    ligne.getIdActe(),
                    ligne.getNumDent(),
                    ligne.getPrixPatient(),
                    ligne.getQuantite() == null || ligne.getQuantite() < 1 ? 1 : ligne.getQuantite());
            statement.executeUpdate();
            keys = statement.getGeneratedKeys();
            if (keys.next()) {
                ligne.setIdLigne(keys.getLong(1));
            }
            return ligne;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement de la ligne de consultation", e);
        } finally {
            JdbcUtil.closeResource(keys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(LigneConsultation ligne) {
        if (ligne == null || ligne.getIdLigne() == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    UPDATE ligne_consultations
                    SET id_acte = ?, num_dent = ?, prix_patient = ?, quantite = ?
                    WHERE id_ligne = ?
                    """, false,
                    ligne.getIdActe(),
                    ligne.getNumDent(),
                    ligne.getPrixPatient(),
                    ligne.getQuantite() == null || ligne.getQuantite() < 1 ? 1 : ligne.getQuantite(),
                    ligne.getIdLigne());
            var affected = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Mise à jour de la ligne de consultation", affected);
            return affected > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de la ligne " + ligne.getIdLigne(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(LigneConsultation ligne) {
        return ligne != null && deleteById(ligne.getIdLigne());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM ligne_consultations WHERE id_ligne = ?", false, identity);
            var affected = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de la ligne de consultation", affected);
            return affected > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression de la ligne " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean deleteByConsultation(Long idConsultation) {
        if (idConsultation == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    "DELETE FROM ligne_consultations WHERE id_consultation = ?",
                    false,
                    idConsultation);
            var affected = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression des lignes de la consultation", affected);
            return affected >= 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression des lignes de la consultation " + idConsultation, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<LigneConsultation> findLignes(String sql, Object... parameters) {
        var result = new ArrayList<LigneConsultation>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                var ligne = RowMappers.toLigneConsultation(resultSet);
                if (ligne.getIdActe() != null) {
                    ligne.setActe(acteRepo.findById(ligne.getIdActe()));
                }
                result.add(ligne);
            }
            return result;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des lignes de consultation", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }
}
