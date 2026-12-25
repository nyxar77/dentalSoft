package ma.dentalSoft.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import ma.dentalSoft.shared.consoleLog.ConsoleLogger;

/**
 * Initialise automatiquement le schéma et le jeu de données de démonstration
 * ({@code db/demo_data.sql}) au premier démarrage lorsque la base est vide.
 * Ne modifie jamais une base déjà peuplée.
 */
public final class DatabaseInitializer {

    private static final String SCHEMA_RESOURCE = "db/schema.sql";
    private static final String DEMO_DATA_RESOURCE = "db/demo_data.sql";

    private DatabaseInitializer() {
    }

    /**
     * Vérifie si la base est vide (tables absentes ou table {@code users} vide).
     * <ul>
     *   <li>Si les tables n'existent pas, crée les tables depuis {@code db/schema.sql}
     *       puis injecte {@code db/demo_data.sql}.</li>
     *   <li>Si les tables existent mais {@code users} est vide, injecte {@code db/demo_data.sql}.</li>
     *   <li>Si des données existent déjà, ne fait rien.</li>
     * </ul>
     */
    public static void initializeIfEmpty(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            boolean usersTableExists = tableExists(connection, "users");
            if (!usersTableExists) {
                ConsoleLogger.info("Première exécution détectée : création du schéma DentalSoft...");
                executeSchemaDdlOnly(connection);
                ConsoleLogger.info("Injection des données de démonstration (2025-2026)...");
                executeSqlScript(connection, DEMO_DATA_RESOURCE);
                ConsoleLogger.info("Base de données DentalSoft initialisée avec succès.");
                return;
            }

            long userCount = countRows(connection, "users");
            if (userCount == 0L) {
                ConsoleLogger.info("Base de données vide détectée : injection des données de démonstration (2025-2026)...");
                executeSqlScript(connection, DEMO_DATA_RESOURCE);
                ConsoleLogger.info("Données de démonstration injectées avec succès.");
            }
        } catch (Exception e) {
            ConsoleLogger.error("Initialisation automatique de la base impossible : " + e.getMessage(), e);
        }
    }

    private static boolean tableExists(Connection connection, String tableName) throws SQLException {
        String catalog = connection.getCatalog();
        try (ResultSet rs = connection.getMetaData().getTables(catalog, null, tableName, new String[]{"TABLE"})) {
            if (rs.next()) {
                return true;
            }
        }
        try (ResultSet rs = connection.getMetaData().getTables(
                catalog, null, tableName.toUpperCase(java.util.Locale.ROOT), new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private static long countRows(Connection connection, String tableName) throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private static void executeSchemaDdlOnly(Connection connection) throws IOException, SQLException {
        String sql = readClasspathResource(SCHEMA_RESOURCE);
        List<String> statements = splitSqlStatements(sql);
        try (Statement stmt = connection.createStatement()) {
            for (String statement : statements) {
                String upper = statement.toUpperCase(java.util.Locale.ROOT);
                if (upper.startsWith("CREATE TABLE") || upper.startsWith("CREATE INDEX")) {
                    stmt.execute(statement);
                }
            }
        }
    }

    private static void executeSqlScript(Connection connection, String resourcePath) throws IOException, SQLException {
        String sql = readClasspathResource(resourcePath);
        List<String> statements = splitSqlStatements(sql);
        boolean previousAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            try (Statement stmt = connection.createStatement()) {
                for (String statement : statements) {
                    stmt.execute(statement);
                }
            }
            connection.commit();
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // Best-effort rollback
            }
            throw e;
        } finally {
            try {
                connection.setAutoCommit(previousAutoCommit);
            } catch (SQLException ignored) {
                // Best-effort restore
            }
        }
    }

    private static String readClasspathResource(String resourcePath) throws IOException {
        try (InputStream in = DatabaseInitializer.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("Ressource SQL introuvable sur le classpath : " + resourcePath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Découpe un script SQL en instructions individuelles en ignorant les commentaires
     * {@code -- ...} et en respectant les chaînes littérales entre apostrophes.
     */
    static List<String> splitSqlStatements(String script) {
        var result = new ArrayList<String>();
        var current = new StringBuilder();
        boolean inSingleQuote = false;
        int len = script.length();

        for (int i = 0; i < len; i++) {
            char c = script.charAt(i);
            char next = (i + 1 < len) ? script.charAt(i + 1) : '\0';

            if (!inSingleQuote && c == '-' && next == '-') {
                while (i < len && script.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }

            if (c == '\'') {
                current.append(c);
                if (inSingleQuote && next == '\'') {
                    current.append(next);
                    i++;
                } else {
                    inSingleQuote = !inSingleQuote;
                }
                continue;
            }

            if (!inSingleQuote && c == ';') {
                String trimmed = current.toString().trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
                current.setLength(0);
                continue;
            }

            current.append(c);
        }

        String trailing = current.toString().trim();
        if (!trailing.isEmpty()) {
            result.add(trailing);
        }
        return result;
    }
}
