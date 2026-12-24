package ma.dentalSoft.repository.jdbcMySql;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicLong;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.StatutConsultation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

/**
 * Base des tests d'intégration des repositories (module Consultations & Actes).
 *
 * <p>Chaque test s'exécute dans une transaction annulée (rollback) à la fin : la base
 * n'est jamais modifiée. Les patients, médecins, RDV et actes nécessaires sont créés
 * par les tests eux-mêmes, donc aucune dépendance aux données de démonstration.</p>
 *
 * <p>En CI ({@code DENTALSOFT_CI=true}) MySQL est obligatoire ; en local, les tests
 * sont ignorés si MySQL n'est pas joignable.</p>
 */
public abstract class RepositoryTestSupport {

    private static final AtomicLong SEQ = new AtomicLong();

    protected Connection connection;

    @BeforeAll
    protected static void ensureSchemaPresent() {
        try (Connection admin = DriverManager.getConnection(
                withParams(setting("DENTALSOFT_DB_URL", "dataSource.url"),
                        "createDatabaseIfNotExist=true&allowMultiQueries=true"),
                setting("DENTALSOFT_DB_USER", "dataSource.user"),
                setting("DENTALSOFT_DB_PASSWORD", "dataSource.pass"))) {
            boolean present;
            try (var rs = admin.getMetaData().getTables(
                    admin.getCatalog(), null, "ligne_consultations", new String[] {"TABLE"})) {
                present = rs.next();
            }
            if (!present) {
                try (Statement st = admin.createStatement()) {
                    st.execute(readSchema());
                }
            }
        } catch (IOException | SQLException e) {
            failOrSkip(e);
        }
    }

    @BeforeEach
    protected void openTransaction() {
        try {
            connection = DriverManager.getConnection(
                    setting("DENTALSOFT_DB_URL", "dataSource.url"),
                    setting("DENTALSOFT_DB_USER", "dataSource.user"),
                    setting("DENTALSOFT_DB_PASSWORD", "dataSource.pass"));
            connection.setAutoCommit(false);
        } catch (SQLException e) {
            failOrSkip(e);
        }
    }

    @AfterEach
    protected void rollbackAndClose() throws SQLException {
        if (connection != null) {
            try {
                connection.rollback();
            } finally {
                connection.close();
            }
        }
    }

    // ------------------------------------------------------------------ fixtures

    protected static String uniq() {
        return Long.toString(System.nanoTime(), 36) + SEQ.incrementAndGet();
    }

    protected long insertUser(String role) throws SQLException {
        var u = uniq();
        return insert("INSERT INTO users (nom, email, mot_de_passe, role, specialite) VALUES (?, ?, ?, ?, ?)",
                "Test " + u, u + "@test.ma", "x", role, "MEDECIN".equals(role) ? "Orthodontie" : null);
    }

    protected long insertPatient() throws SQLException {
        var u = uniq();
        return insert("INSERT INTO patients (nom_p, prenom_p, age, email, tel) VALUES (?, ?, ?, ?, ?)",
                "Nom" + u, "Prenom" + u, 30, u + "@patient.ma", "0600000000");
    }

    protected long insertRdv(long idPatient, long idMedecin, long idSecretaire) throws SQLException {
        long idDm = insert(
                "INSERT INTO dossier_medical (date_creation, id_patient, id_medecin_traitant) VALUES (?, ?, ?)",
                Date.valueOf(LocalDate.now()), idPatient, idMedecin);
        return insert(
                "INSERT INTO rdv (date, heure, motif, statut, id_secretaire, id_medecin, id_dm)"
                        + " VALUES (?, '09:00:00', 'Test', 'PLANIFIE', ?, ?, ?)",
                Date.valueOf(LocalDate.now()), idSecretaire, idMedecin, idDm);
    }

    protected Acte saveActe(ActeRepoImpl repo, String prix) {
        var acte = new Acte("T" + uniq(), "Acte test " + uniq(), new BigDecimal(prix));
        acte.setDureeEstimeeMin(30);
        return repo.save(acte);
    }

    protected Consultation saveConsultation(
            ConsultationRepoImpl repo, long idPatient, long idMedecin, StatutConsultation statut) {
        var c = new Consultation(idPatient, idMedecin);
        c.setStatut(statut);
        c.setNoteMedecin("note " + uniq());
        return repo.save(c);
    }

    protected static void assertMoney(String expected, BigDecimal actual) {
        org.junit.jupiter.api.Assertions.assertNotNull(actual);
        org.junit.jupiter.api.Assertions.assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "attendu " + expected + " mais obtenu " + actual);
    }

    private long insert(String sql, Object... params) throws SQLException {
        try (var ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
            try (var keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    // ------------------------------------------------------------------ config

    private static void failOrSkip(Exception e) {
        if ("true".equalsIgnoreCase(System.getenv("DENTALSOFT_CI"))) {
            throw new AssertionError("MySQL doit être joignable en CI : " + e.getMessage(), e);
        }
        Assumptions.assumeTrue(false, "MySQL indisponible, tests repository ignorés : " + e.getMessage());
    }

    private static String withParams(String url, String params) {
        return url + (url.contains("?") ? "&" : "?") + params;
    }

    private static String setting(String envKey, String propKey) {
        var env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        var props = new Properties();
        try (InputStream in = RepositoryTestSupport.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                throw new IllegalStateException("application.properties introuvable");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        var v = props.getProperty(propKey);
        return v == null ? "" : v.trim();
    }

    private static String readSchema() throws IOException {
        try (InputStream in = RepositoryTestSupport.class.getClassLoader()
                .getResourceAsStream("db/schema.sql")) {
            if (in == null) {
                throw new IOException("db/schema.sql introuvable");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
