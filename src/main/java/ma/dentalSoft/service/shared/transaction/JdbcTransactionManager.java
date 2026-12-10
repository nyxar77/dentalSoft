package ma.dentalSoft.service.shared.transaction;

import java.sql.Connection;
import java.sql.SQLException;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Exécute plusieurs opérations JDBC sur une même connexion en garantissant
 * commit, rollback et restauration de l'auto-commit.
 */
public class JdbcTransactionManager {

    private final Connection connection;

    public JdbcTransactionManager(Connection connection) {
        if (connection == null) {
            throw new ServiceException("La connexion JDBC est obligatoire");
        }
        this.connection = connection;
    }

    public <T> T execute(TransactionCallback<T> callback) {
        if (callback == null) {
            throw new ServiceException("Le traitement transactionnel est obligatoire");
        }

        boolean localTransaction = false;
        try {
            if (connection.getAutoCommit()) {
                connection.setAutoCommit(false);
                localTransaction = true;
            }

            T result = callback.execute();
            if (localTransaction) {
                connection.commit();
            }
            return result;
        } catch (Exception exception) {
            rollback(localTransaction, exception);
            if (exception instanceof ServiceException serviceException) {
                throw serviceException;
            }
            throw new ServiceException("Échec de la transaction JDBC", exception);
        } finally {
            restoreAutoCommit(localTransaction);
        }
    }

    private void rollback(boolean localTransaction, Exception originalException) {
        if (!localTransaction) {
            return;
        }
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
        }
    }

    private void restoreAutoCommit(boolean localTransaction) {
        if (!localTransaction) {
            return;
        }
        try {
            connection.setAutoCommit(true);
        } catch (SQLException exception) {
            throw new ServiceException("Impossible de restaurer l'auto-commit JDBC", exception);
        }
    }
}
