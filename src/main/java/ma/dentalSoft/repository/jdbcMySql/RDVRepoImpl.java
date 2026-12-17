
package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.RDVRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;

public class RDVRepoImpl implements RDVRepo {

    private static final String SELECT_COLUMNS =
            "id_rdv, date, heure, motif, statut, "
                    + "id_secretaire, id_medecin, id_dm";

    private final Connection connection;

    public RDVRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<RDV> findAll() {
        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM rdv ORDER BY date, heure";

        List<RDV> rendezVous = new ArrayList<>();

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                rendezVous.add(mapResultSet(resultSet));
            }

            return rendezVous;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des rendez-vous", e);
        }
    }

    @Override
    public RDV findById(Long identity) {
        if (identity == null) {
            return null;
        }

        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM rdv WHERE id_rdv = ?";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(connection, sql, false, identity);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return mapResultSet(resultSet);
            }

            return null;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche du rendez-vous " + identity, e);
        }
    }

    @Override
    public RDV save(RDV newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException(
                    "Le rendez-vous à enregistrer ne peut pas être null");
        }

        String sql = "INSERT INTO rdv "
                + "(date, heure, motif, statut, id_secretaire, id_medecin, id_dm) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection,
                             sql,
                             true,
                             newElement.getDate(),
                             newElement.getHeure(),
                             newElement.getMotif(),
                             newElement.getStatut() == null
                                     ? StatutRDV.PLANIFIE.name()
                                     : newElement.getStatut().name(),
                             newElement.getIdSecretaire(),
                             newElement.getIdMedecin(),
                             newElement.getIdDm())) {

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du rendez-vous", affectedRows);

            if (affectedRows == 0) {
                throw new RepositoryException(
                        "Aucun rendez-vous n'a été ajouté");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new RepositoryException(
                            "MySQL n'a retourné aucun identifiant de rendez-vous");
                }

                newElement.setIdRdv(generatedKeys.getLong(1));
            }

            if (newElement.getStatut() == null) {
                newElement.setStatut(StatutRDV.PLANIFIE);
            }

            return newElement;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement du rendez-vous", e);
        }
    }

    @Override
    public boolean update(RDV newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdRdv() == null) {
            return false;
        }

        String sql = "UPDATE rdv SET "
                + "date = ?, heure = ?, motif = ?, statut = ?, "
                + "id_secretaire = ?, id_medecin = ?, id_dm = ? "
                + "WHERE id_rdv = ?";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection,
                             sql,
                             false,
                             newValuesElement.getDate(),
                             newValuesElement.getHeure(),
                             newValuesElement.getMotif(),
                             newValuesElement.getStatut() == null
                                     ? null
                                     : newValuesElement.getStatut().name(),
                             newValuesElement.getIdSecretaire(),
                             newValuesElement.getIdMedecin(),
                             newValuesElement.getIdDm(),
                             newValuesElement.getIdRdv())) {

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(
                    "Modification du rendez-vous", affectedRows);

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du rendez-vous "
                            + newValuesElement.getIdRdv(),
                    e);
        }
    }

    @Override
    public boolean delete(RDV element) {
        return element != null && deleteById(element.getIdRdv());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }

        String sql = "DELETE FROM rdv WHERE id_rdv = ?";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(connection, sql, false, identity)) {

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(
                    "Suppression du rendez-vous", affectedRows);

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression du rendez-vous " + identity,
                    e);
        }
    }

    @Override
    public boolean updateStatut(Long idRdv, StatutRDV nouveauStatut) {
        if (idRdv == null || nouveauStatut == null) {
            return false;
        }

        String sql = "UPDATE rdv SET statut = ? WHERE id_rdv = ?";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection,
                             sql,
                             false,
                             nouveauStatut.name(),
                             idRdv)) {

            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(
                    "Modification du statut du rendez-vous", affectedRows);

            return affectedRows > 0;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du statut du rendez-vous "
                            + idRdv,
                    e);
        }
    }

    // Vérifier si un médecin possède déjà un rendez-vous sur un créneau
    @Override
    public boolean existeRendezVousPourMedecin(
            Long idMedecin,
            LocalDate date,
            LocalTime heure) {

        if (idMedecin == null || date == null || heure == null) {
            return false;
        }

        String sql = "SELECT COUNT(*) FROM rdv "
                + "WHERE id_medecin = ? "
                + "AND date = ? "
                + "AND heure = ? "
                + "AND statut <> ?";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection,
                             sql,
                             false,
                             idMedecin,
                             date,
                             heure,
                             StatutRDV.ANNULE.name());
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt(1) > 0;
            }

            return false;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la vérification de disponibilité du médecin",
                    e);
        }
    }

    // Vérifier les conflits en excluant le rendez-vous modifié
    @Override
    public boolean existeAutreRendezVousPourMedecin(
            Long idMedecin,
            LocalDate date,
            LocalTime heure,
            Long idRdvExclu) {

        if (idMedecin == null || date == null
                || heure == null || idRdvExclu == null) {
            return false;
        }

        String sql = "SELECT COUNT(*) FROM rdv "
                + "WHERE id_medecin = ? "
                + "AND date = ? "
                + "AND heure = ? "
                + "AND statut <> ? "
                + "AND id_rdv <> ?";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection,
                             sql,
                             false,
                             idMedecin,
                             date,
                             heure,
                             StatutRDV.ANNULE.name(),
                             idRdvExclu);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt(1) > 0;
            }

            return false;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la vérification des autres rendez-vous",
                    e);
        }
    }

    // ==========================================
    // GESTION DE L'AGENDA
    // ==========================================

    // 1. Récupérer les rendez-vous d'une date précise
    @Override
    public List<RDV> findByDate(LocalDate date) {

        List<RDV> rendezVous = new ArrayList<>();

        if (date == null) {
            return rendezVous;
        }

        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM rdv WHERE date = ? "
                + "ORDER BY date, heure";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(connection, sql, false, date);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                rendezVous.add(mapResultSet(resultSet));
            }

            return rendezVous;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des rendez-vous par date",
                    e);
        }
    }

    // 2. Récupérer les rendez-vous entre deux dates
    @Override
    public List<RDV> findByPeriod(
            LocalDate dateDebut,
            LocalDate dateFin) {

        List<RDV> rendezVous = new ArrayList<>();

        if (dateDebut == null || dateFin == null
                || dateDebut.isAfter(dateFin)) {
            return rendezVous;
        }

        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM rdv WHERE date BETWEEN ? AND ? "
                + "ORDER BY date, heure";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection, sql, false, dateDebut, dateFin);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                rendezVous.add(mapResultSet(resultSet));
            }

            return rendezVous;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des rendez-vous par période",
                    e);
        }
    }

    // 3. Récupérer les rendez-vous d'un médecin
    @Override
    public List<RDV> findByMedecin(Long idMedecin) {

        List<RDV> rendezVous = new ArrayList<>();

        if (idMedecin == null) {
            return rendezVous;
        }

        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM rdv WHERE id_medecin = ? "
                + "ORDER BY date, heure";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection, sql, false, idMedecin);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                rendezVous.add(mapResultSet(resultSet));
            }

            return rendezVous;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des rendez-vous par médecin",
                    e);
        }
    }

    // 4. Récupérer les rendez-vous selon leur statut
    @Override
    public List<RDV> findByStatut(StatutRDV statut) {

        List<RDV> rendezVous = new ArrayList<>();

        if (statut == null) {
            return rendezVous;
        }

        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM rdv WHERE statut = ? "
                + "ORDER BY date, heure";

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection, sql, false, statut.name());
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                rendezVous.add(mapResultSet(resultSet));
            }

            return rendezVous;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des rendez-vous par statut",
                    e);
        }
    }

    // ==========================================
    // MAPPING
    // ==========================================

    @Override
    public List<RDV> findByMedecin(Long idMedecin) {
        if (idMedecin == null) {
            return List.of();
        }

        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM rdv WHERE id_medecin = ? ORDER BY date, heure";

        List<RDV> rendezVous = new ArrayList<>();

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(connection, sql, false, idMedecin);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                rendezVous.add(mapResultSet(resultSet));
            }

            return rendezVous;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la récupération des rendez-vous du médecin " + idMedecin, e);
        }
    }

    @Override
    public List<RDV> findDisponiblesPourConsultation(Long idMedecin, LocalDate dateMaxInclusive) {
        StringBuilder sql = new StringBuilder("""
                SELECT r.id_rdv, r.date, r.heure, r.motif, r.statut,
                       r.id_secretaire, r.id_medecin, r.id_dm,
                       dm.id_patient AS id_patient
                FROM rdv r
                INNER JOIN dossier_medical dm ON dm.id_dm = r.id_dm
                WHERE r.statut IN ('PLANIFIE', 'CONFIRME')
                  AND r.id_rdv NOT IN (
                      SELECT c.id_rdv FROM consultations c WHERE c.id_rdv IS NOT NULL
                  )
                """);
        List<Object> params = new ArrayList<>();
        if (idMedecin != null) {
            sql.append(" AND r.id_medecin = ?");
            params.add(idMedecin);
        }
        if (dateMaxInclusive != null) {
            sql.append(" AND r.date <= ?");
            params.add(dateMaxInclusive);
        }
        sql.append(" ORDER BY r.date, r.heure");

        List<RDV> result = new ArrayList<>();

        try (PreparedStatement statement =
                     JdbcUtil.prepareStatement(
                             connection, sql.toString(), false, params.toArray());
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                RDV rdv = mapResultSet(resultSet);
                long idPatient = resultSet.getLong("id_patient");
                if (!resultSet.wasNull()) {
                    rdv.setIdPatient(idPatient);
                }
                result.add(rdv);
            }

            return result;

        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche des RDV disponibles pour consultation", e);
        }
    }

    private RDV mapResultSet(ResultSet resultSet) throws SQLException {
        RDV rdv = new RDV();

        rdv.setIdRdv(resultSet.getLong("id_rdv"));
        rdv.setDate(resultSet.getDate("date").toLocalDate());
        rdv.setHeure(resultSet.getTime("heure").toLocalTime());
        rdv.setMotif(resultSet.getString("motif"));
        rdv.setStatut(
                StatutRDV.valueOf(resultSet.getString("statut")));
        rdv.setIdSecretaire(resultSet.getLong("id_secretaire"));
        rdv.setIdMedecin(resultSet.getLong("id_medecin"));
        rdv.setIdDm(resultSet.getLong("id_dm"));

        return rdv;
    }
}
