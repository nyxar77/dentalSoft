package ma.dentalSoft.service.shared.transaction;

/**
 * Unité de travail exécutée dans une transaction JDBC.
 */
@FunctionalInterface
public interface TransactionCallback<T> {
    T execute() throws Exception;
}
