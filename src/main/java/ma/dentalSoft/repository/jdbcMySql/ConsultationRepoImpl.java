package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;
import ma.dentalSoft.repository.jdbc.RowMappers;

/**
 * Repository JDBC/MySQL de la table consultations.
 * Le chargement enrichit l'entité avec ses lignes ; leur écriture est orchestrée
 * par la couche service.
 */
public class ConsultationRepoImpl implements ConsultationRepo {

    private static final String SELECT_COLUMNS = """
            id_consultation, id_rdv, id_patient, id_medecin,
            date_consultation, note_medecin, statut
            """;

    private final Connection connection;
    private final LigneConsultationRepo ligneRepo;

    public ConsultationRepoImpl(Connection connection) {
        this.connection = connection;
        this.ligneRepo = new LigneConsultationRepoImpl(connection);
    }

    public ConsultationRepoImpl(Connection connection, LigneConsultationRepo ligneRepo) {
        this.connection = connection;
        this.ligneRepo = ligneRepo;
    }

    @Override
    public List<Consultation> findAll() {
        return findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations ORDER BY date_consultation DESC");
    }

    @Override
    public Consultation findById(Long identity) {
        if (identity == null) return null;
        var list = findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations WHERE id_consultation = ?", identity);
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public List<Consultation> findByPatient(Long idPatient) {
        if (idPatient == null) return List.of();
        return findConsultations(
                "SELECT " + SELECT_COLUMNS
                        + " FROM consultations WHERE id_patient = ? ORDER BY date_consultation DESC",
                idPatient);
    }

    @Override
    public List<Consultation> findByMedecin(Long idMedecin) {
        if (idMedecin == null) return List.of();
        return findConsultations(
                "SELECT " + SELECT_COLUMNS
                        + " FROM consultations WHERE id_medecin = ? ORDER BY date_consultation DESC",
                idMedecin);
    }

    @Override
    public List<Consultation> findByStatut(StatutConsultation statut) {
        if (statut == null) return List.of();
        return findConsultations(
                "SELECT " + SELECT_COLUMNS
                        + " FROM consultations WHERE statut = ? ORDER BY date_consultation DESC",
                statut.name());
    }

    @Override
    public Consultation findByRdv(Long idRdv) {
        if (idRdv == null) return null;
        var list = findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations WHERE id_rdv = ?", idRdv);
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public Consultation save(Consultation consultation) {
        if (consultation == null) {
            throw new IllegalArgumentException("La consultation ne peut pas être null");
        }
        PreparedStatement statement = null;
        ResultSet keys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    INSERT INTO consultations
                        (id_rdv, id_patient, id_medecin, date_consultation, note_medecin, statut)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, true,
                    consultation.getIdRdv(),
                    consultation.getIdPatient(),
                    consultation.getIdMedecin(),
                    consultation.getDateConsultation() == null
                            ? Timestamp.valueOf(java.time.LocalDateTime.now())
                            : Timestamp.valueOf(consultation.getDateConsultation()),
                    consultation.getNoteMedecin(),
                    consultation.getStatut() == null
                            ? StatutConsultation.EN_COURS.name()
                            : consultation.getStatut().name());
            statement.executeUpdate();
            keys = statement.getGeneratedKeys();
            if (keys.next()) {
                consultation.setIdConsultation(keys.getLong(1));
            }
            return consultation;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de la consultation", e);
        } finally {
            JdbcUtil.closeResource(keys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Consultation consultation) {
        if (consultation == null || consultation.getIdConsultation() == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    UPDATE consultations
                    SET id_rdv = ?, id_patient = ?, id_medecin = ?,
                        date_consultation = ?, note_medecin = ?, statut = ?
                    WHERE id_consultation = ?
                    """, false,
                    consultation.getIdRdv(),
                    consultation.getIdPatient(),
                    consultation.getIdMedecin(),
                    consultation.getDateConsultation() == null
                            ? null
                            : Timestamp.valueOf(consultation.getDateConsultation()),
                    consultation.getNoteMedecin(),
                    consultation.getStatut() == null
                            ? StatutConsultation.EN_COURS.name()
                            : consultation.getStatut().name(),
                    consultation.getIdConsultation());
            var affected = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Mise à jour de la consultation", affected);
            return affected > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de la consultation "
                            + consultation.getIdConsultation(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Consultation consultation) {
        return consultation != null && deleteById(consultation.getIdConsultation());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) return false;
        // Les lignes sont supprimées par CASCADE
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM consultations WHERE id_consultation = ?", false, identity);
            var affected = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de la consultation", affected);
            return affected > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression de la consultation " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Consultation> findConsultations(String sql, Object... parameters) {
        var result = new ArrayList<Consultation>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                var consultation = RowMappers.toConsultation(resultSet);
                var lignes = ligneRepo.findByConsultation(consultation.getIdConsultation());
                consultation.chargerLignes(lignes);
                result.add(consultation);
            }
            return result;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des consultations", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }
}
