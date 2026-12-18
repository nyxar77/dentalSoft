package ma.dentalSoft.service.impl;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Savepoint;
import ma.dentalSoft.repository.jdbcMySql.RepositoryTestSupport;

/**
 * Base des tests de la couche Service (module Consultations &amp; Actes).
 *
 * <p>Les services ouvrent leurs propres transactions (setAutoCommit / commit / rollback).
 * Pour que la base ne soit jamais modifiée, on leur donne une connexion « enveloppe » :
 * <ul>
 *   <li>{@code setAutoCommit(false)} pose un point de sauvegarde (savepoint) ;</li>
 *   <li>{@code commit()} libère ce point de sauvegarde (rien n'est réellement validé) ;</li>
 *   <li>{@code rollback()} revient à ce point de sauvegarde : seule l'opération du service
 *       en échec est annulée, les données préparées par le test restent visibles.</li>
 * </ul>
 * La vraie transaction du test est annulée à la fin (voir {@link RepositoryTestSupport}).</p>
 */
abstract class ServiceTestSupport extends RepositoryTestSupport {

    /** Nombre de commit() demandés par les services depuis la création de la connexion. */
    protected int commits;

    /** Nombre de rollback() demandés par les services depuis la création de la connexion. */
    protected int rollbacks;

    /** Connexion à injecter dans les services (à appeler après l'ouverture de la connexion de test). */
    protected Connection serviceConnection() {
        final Savepoint[] current = new Savepoint[1];
        InvocationHandler handler = (proxy, method, args) -> {
            try {
                switch (method.getName()) {
                    case "getAutoCommit":
                        return Boolean.TRUE;
                    case "setAutoCommit":
                        if (Boolean.FALSE.equals(args[0])) {
                            current[0] = connection.setSavepoint();
                        }
                        return null;
                    case "commit":
                        if (current[0] != null) {
                            connection.releaseSavepoint(current[0]);
                            current[0] = null;
                        }
                        commits++;
                        return null;
                    case "rollback":
                        if (args == null || args.length == 0) {
                            if (current[0] != null) {
                                connection.rollback(current[0]);
                                current[0] = null;
                            }
                            rollbacks++;
                            return null;
                        }
                        break;
                    case "close":
                        return null;
                    default:
                        break;
                }
                return method.invoke(connection, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        };
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[] {Connection.class}, handler);
    }
}
