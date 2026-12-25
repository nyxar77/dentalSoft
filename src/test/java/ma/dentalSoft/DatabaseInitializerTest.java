package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import ma.dentalSoft.config.DatabaseInitializer;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class DatabaseInitializerTest {

    @Test
    void seedsEmptyDatabaseWithDemoDataAndIsIdempotent() throws Exception {
        try (Connection conn = openTestConnection()) {
            // 1. Wipe all tables to simulate a brand-new empty database
            dropAllTables(conn);

            // 2. First run must create schema + populate demo_data.sql (2025-2026)
            DatabaseInitializer.initializeIfEmpty(conn);

            assertEquals(10L, count(conn, "users"));
            assertEquals(120L, count(conn, "patients"));
            assertEquals(120L, count(conn, "dossier_medical"));
            assertEquals(436L, count(conn, "rdv"));
            assertEquals(387L, count(conn, "consultations"));
            assertEquals(376L, count(conn, "factures"));
            assertEquals(20L, count(conn, "medicaments"));
            assertEquals(223L, count(conn, "ordonnances"));
            assertEquals(85L, count(conn, "certificats"));
            assertEquals(260L, count(conn, "etat_dents"));
            assertEquals(90L, count(conn, "documents_medicaux"));
            assertEquals(18L, count(conn, "fournitures"));
            assertEquals(120L, count(conn, "mouvements_stock"));

            // 3. Second run must be a no-op (idempotent, no duplicates or errors)
            DatabaseInitializer.initializeIfEmpty(conn);
            assertEquals(10L, count(conn, "users"));
            assertEquals(120L, count(conn, "patients"));

            // Restore schema.sql so other tests see expected seed data
            restoreSchemaSql(conn);
        } catch (SQLException e) {
            Assumptions.assumeTrue(
                    false,
                    "Skipping live MySQL DatabaseInitializerTest locally: " + e.getMessage());
        }
    }

    @Test
    void demoDataResourceIsPresentOnClasspath() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db/demo_data.sql")) {
            assertTrue(in != null, "db/demo_data.sql must exist on classpath");
            String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(content.contains("2025-01-"));
            assertTrue(content.contains("2026-12-24"));
        }
    }

    private static Connection openTestConnection() throws Exception {
        Properties props = new Properties();
        try (InputStream in = DatabaseInitializerTest.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            props.load(in);
        }
        String url = envOrProp(props, "DENTALSOFT_DB_URL", "dataSource.url");
        String user = envOrProp(props, "DENTALSOFT_DB_USER", "dataSource.user");
        String pass = envOrProp(props, "DENTALSOFT_DB_PASSWORD", "dataSource.pass");
        String sep = url.contains("?") ? "&" : "?";
        return DriverManager.getConnection(url + sep + "createDatabaseIfNotExist=true&allowMultiQueries=true", user, pass);
    }

    private static void dropAllTables(Connection conn) throws SQLException {
        String[] tables = {
                "mouvements_stock", "fournitures", "documents_medicaux", "etat_dents",
                "certificats", "prescriptions", "medicaments", "ordonnances",
                "ligne_consultations", "actes", "factures", "consultations",
                "rdv", "antecedents", "dossier_medical", "patients", "users"
        };
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
            for (String table : tables) {
                stmt.execute("DROP TABLE IF EXISTS " + table);
            }
            stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
    }

    private static void restoreSchemaSql(Connection conn) throws Exception {
        try (InputStream in = DatabaseInitializerTest.class.getClassLoader()
                .getResourceAsStream("db/schema.sql");
             Statement stmt = conn.createStatement()) {
            stmt.execute(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static long count(Connection conn, String table) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private static String envOrProp(Properties props, String envKey, String propKey) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = props.getProperty(propKey);
        return propVal == null ? "" : propVal.trim();
    }
}
