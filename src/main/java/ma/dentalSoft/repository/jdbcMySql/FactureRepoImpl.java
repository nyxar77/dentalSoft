package ma.dentalSoft.repository.jdbcMySql;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.FactureRepo;
import ma.dentalSoft.repository.jdbc.JdbcUtil;
import ma.dentalSoft.repository.jdbc.RowMappers;

/**
 * Implémentation JDBC/MySQL de base du repository des factures.
 */
public final class FactureRepoImpl implements FactureRepo {

    private static final String SELECT_COLUMNS =
            "id, montant_total, montant_paye, date, statut, id_consultation";

    private final Connection connection;

    public FactureRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Facture> findAll() {
        var sql = "SELECT " + SELECT_COLUMNS + " FROM factures ORDER BY date DESC, id DESC";
        var factures = new ArrayList<Facture>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                factures.add(RowMappers.toFacture(resultSet));
            }
            return factures;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des factures", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Facture findById(Long identity) {
        if (identity == null) {
            return null;
        }

        var sql = "SELECT " + SELECT_COLUMNS + " FROM factures WHERE id = ?";
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);
            resultSet = statement.executeQuery();
            return resultSet.next() ? RowMappers.toFacture(resultSet) : null;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la recherche de la facture " + identity, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Optional<Facture> findByConsultationId(Long idConsultation) {
        if (idConsultation == null) {
            return Optional.empty();
        }

        var sql = "SELECT " + SELECT_COLUMNS + " FROM factures WHERE id_consultation = ?";
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, idConsultation);
            resultSet = statement.executeQuery();
            return resultSet.next() ? Optional.of(RowMappers.toFacture(resultSet)) : Optional.empty();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche de la facture pour la consultation " + idConsultation, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<Facture> findByStatut(StatutFacture statut) {
        if (statut == null) {
            return List.of();
        }

        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM factures WHERE statut = ? ORDER BY date DESC, id DESC";
        var factures = new ArrayList<Facture>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, statut.name());
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                factures.add(RowMappers.toFacture(resultSet));
            }
            return factures;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture des factures au statut " + statut, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<Facture> findImpayees() {
        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM factures WHERE statut IN ('NON_PAYEE', 'PARTIELLE') ORDER BY date DESC, id DESC";
        var factures = new ArrayList<Facture>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                factures.add(RowMappers.toFacture(resultSet));
            }
            return factures;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des factures impayées", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<Facture> findByDateBetween(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null) {
            return findAll();
        }

        var sql = "SELECT " + SELECT_COLUMNS
                + " FROM factures WHERE date BETWEEN ? AND ? ORDER BY date DESC, id DESC";
        var factures = new ArrayList<Facture>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    Date.valueOf(dateDebut),
                    Date.valueOf(dateFin)
            );
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                factures.add(RowMappers.toFacture(resultSet));
            }
            return factures;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture des factures entre " + dateDebut + " et " + dateFin, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Facture save(Facture newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("La facture à enregistrer ne peut pas être null");
        }

        var sql = "INSERT INTO factures (montant_total, montant_paye, date, statut, id_consultation) "
                + "VALUES (?, ?, ?, ?, ?)";
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;

        var statut = newElement.getStatut() != null ? newElement.getStatut() : StatutFacture.NON_PAYEE;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    true,
                    newElement.getMontantTotal(),
                    newElement.getMontantPaye(),
                    Date.valueOf(newElement.getDate()),
                    statut.name(),
                    newElement.getIdConsultation()
            );
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Création d'une facture", affectedRows);

            if (affectedRows == 0) {
                throw new RepositoryException("Aucune facture n'a été créée");
            }

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de facture");
            }
            newElement.setId(generatedKeys.getLong(1));
            newElement.setStatut(statut);
            return newElement;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de la facture", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Facture newValuesElement) {
        if (newValuesElement == null || newValuesElement.getId() == null) {
            return false;
        }

        var sql = "UPDATE factures SET montant_total = ?, montant_paye = ?, date = ?, statut = ?, "
                + "id_consultation = ? WHERE id = ?";
        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    newValuesElement.getMontantTotal(),
                    newValuesElement.getMontantPaye(),
                    Date.valueOf(newValuesElement.getDate()),
                    newValuesElement.getStatut().name(),
                    newValuesElement.getIdConsultation(),
                    newValuesElement.getId()
            );
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de la facture", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de la facture " + newValuesElement.getId(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Facture element) {
        return element != null && deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }

        var sql = "DELETE FROM factures WHERE id = ?";
        PreparedStatement statement = null;

        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, identity);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de la facture", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de la facture " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }
}
