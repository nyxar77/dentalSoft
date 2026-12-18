package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.PaiementDTO;
import ma.dentalSoft.dto.security.AuthRequest;
import ma.dentalSoft.service.api.ConsultationService;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.service.security.api.AuthService;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.controllers.FactureController;
import ma.dentalSoft.ui.controllers.LoginController;
import ma.dentalSoft.ui.controllers.MedicamentController;
import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.controllers.UserController;
import ma.dentalSoft.ui.views.DentalSoftWorkspaceFrame;
import ma.dentalSoft.ui.views.LoginUI;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import ma.dentalSoft.ui.views.MedicamentCatalogPanel;
import javax.swing.JFrame;
/**
 * End-to-end integration and launch test against MySQL + Swing UI.
 *
 * <ul>
 *   <li>In CI ({@code DENTALSOFT_CI=true}), MySQL and Xvfb display are strictly required.</li>
 *   <li>Locally, if MySQL is not running yet, tests skip with instructions to start Compose.</li>
 * </ul>
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApplicationLaunchIntegrationTest {

    private static boolean dbReady = false;

    @BeforeAll
    static void setUpDatabaseSchema() throws Exception {
        boolean strictCi = isStrictCi();
        try (Connection adminConn = openMultiQueryConnection()) {
            applySchemaScript(adminConn);
            dbReady = true;
        } catch (SQLException e) {
            if (strictCi) {
                throw new AssertionError(
                        "MySQL database MUST be reachable in CI, but connection/schema failed: "
                                + e.getMessage(),
                        e);
            }
            Assumptions.assumeTrue(
                    false,
                    "Skipping live MySQL integration tests locally (start DB with `docker compose up -d` or `podman compose up -d`): "
                            + e.getMessage());
        }
    }

    @AfterAll
    static void restoreCleanDemoData() {
        if (!dbReady) {
            return;
        }
        try (Connection adminConn = openMultiQueryConnection()) {
            applySchemaScript(adminConn);
        } catch (Exception ignored) {
            // Best-effort cleanup so local dev DB returns to clean seed data.
        }
    }

    @Test
    @Order(1)
    void executesAllModulesAgainstMySql() throws Exception {
        var ctx = ApplicationContext.getInstance();
        Connection ctxConnection = ctx.getBean(Connection.class);
        assertNotNull(ctxConnection, "ApplicationContext JDBC Connection must be initialized");
        assertFalse(ctxConnection.isClosed(), "ApplicationContext JDBC Connection must be open");

        // 1. Patients module (seeded + CRUD)
        PatientService patientService = ctx.getBean(PatientService.class);
        assertNotNull(patientService);
        var initialPatients = patientService.getPatientsSortedByName();
        assertEquals(3, initialPatients.size(), "Expected 3 seeded patients from schema.sql");

        Patient tempPatient = Patient.builder()
                .nom("TestNom")
                .prenom("TestPrenom")
                .age(30)
                .email("integration.test@dentalsoft.ma")
                .tel("0600000000")
                .build();
        Patient savedPatient = patientService.save(tempPatient);
        assertNotNull(savedPatient.getIdPatient());
        assertTrue(patientService.deleteById(savedPatient.getIdPatient()));

        // 2. Users module (polymorphic Admin / Medecin / Secretaire)
        UserController userController = ctx.getBean(UserController.class);
        assertNotNull(userController);
        assertEquals(3, userController.listerUtilisateurs().size(), "Expected 3 seeded users");

        // 3. Actes & Consultations module
        ActeController acteController = ctx.getBean(ActeController.class);
        ConsultationController consultationController = ctx.getBean(ConsultationController.class);
        ConsultationService consultationService = ctx.getBean(ConsultationService.class);
        assertNotNull(acteController);
        assertNotNull(consultationController);
        assertNotNull(consultationService);
        assertEquals(12, acteController.listAll().size(), "Expected 12 seeded dental acts");

        var startedConsult = consultationService.startFromRdv(
                new ConsultationStartRequest(null, 1L, 2L, "Test intégration CI"));
        var consultWithLine = consultationService.addLigne(
                startedConsult.idConsultation(),
                new LigneConsultationRequest(3L, 11, null, 2));
        assertEquals(new BigDecimal("400.00"), consultWithLine.montantTotal());

        // 4. Facturation, Paiements, Caisse & Export PDF (Sprint 2 — linked to the created consultation)
        FactureController factureController = ctx.getBean(FactureController.class);
        assertNotNull(factureController);
        var facture = factureController.genererFactureDepuisConsultation(startedConsult.idConsultation());
        var loadedFacture = factureController.consulterFacture(facture.getId());
        assertNotNull(loadedFacture);
        assertEquals(StatutFacture.NON_PAYEE, loadedFacture.getStatut());
        assertEquals(new BigDecimal("400.00"), loadedFacture.getMontantTotal());
        assertEquals(new BigDecimal("400.00"), loadedFacture.getResteAPayer());

        // Paiement partiel transactionnel (150.00 -> PARTIELLE, reste 250.00)
        var partialFacture = factureController.enregistrerPaiement(
                new PaiementDTO(facture.getId(), new BigDecimal("150.00")));
        assertEquals(StatutFacture.PARTIELLE, partialFacture.getStatut());
        assertEquals(new BigDecimal("250.00"), partialFacture.getResteAPayer());

        // Refus d'un sur-paiement (300 > 250) avec rollback propre
        assertThrows(
                IllegalArgumentException.class,
                () -> factureController.enregistrerPaiement(
                        new PaiementDTO(facture.getId(), new BigDecimal("300.00"))));
        assertEquals(new BigDecimal("150.00"),
                factureController.consulterFacture(facture.getId()).getMontantPaye());

        // Solde complet (250.00 -> PAYEE, reste 0.00) + synthèse caisse
        var paidFacture = factureController.enregistrerPaiement(
                new PaiementDTO(facture.getId(), new BigDecimal("250.00")));
        assertEquals(StatutFacture.PAYEE, paidFacture.getStatut());
        assertEquals(new BigDecimal("0.00"), paidFacture.getResteAPayer());

        var caisse = factureController.calculerResumeCaisse();
        assertEquals(1, caisse.nombrePayees());
        assertEquals(new BigDecimal("400.00"), caisse.totalEncaisse());

        Path tempPdf = Files.createTempFile("dentalsoft-facture-e2e-", ".pdf");
        try {
            Path exported = factureController.exporterFacturePdf(facture.getId(), tempPdf);
            assertTrue(Files.isRegularFile(exported) && Files.size(exported) > 500);
        } finally {
            Files.deleteIfExists(tempPdf);
        }

        // 5. Medicaments module
        MedicamentService medicamentService = ctx.getBean(MedicamentService.class);
        assertNotNull(medicamentService);
        assertEquals(3, medicamentService.findAll().size(), "Expected 3 seeded medicaments");

        // 6. Auth module against MySQL seeded users
        assertTrue(ctx.isReady(), "ApplicationContext must report ready");
        AuthService authService = ctx.getBean(AuthService.class);
        assertNotNull(authService);
        var authResult = authService.authenticate(new AuthRequest("admin@dentalsoft.ma", "admin123"));
        assertTrue(authResult.isSuccess(), "Seeded admin account should authenticate cleanly");
        assertNotNull(authResult.getPrincipal());
        authService.logout();
    }

    @Test
    @Order(2)
    void launchesMainApplicationEntrypointCleanly() {
        assertDoesNotThrow(() -> DentalSoftApp.main(new String[]{"--cli"}));
        assertNotNull(ApplicationContext.getInstance().getBean(PatientController.class));
        assertNotNull(ApplicationContext.getInstance().getBean(LoginController.class));
    }


    @Test
    @Order(3)
    void launchesSwingMedicamentUiCleanly() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            if (isStrictCi()) {
                throw new AssertionError(
                        "Swing UI launch test requires an X11/Xvfb display in CI, but JVM is headless");
            }
            Assumptions.assumeFalse(true,
                    "Skipping Swing window instantiation in headless local shell");
        }

        MedicamentService service =
                ApplicationContext.getInstance().getBean(MedicamentService.class);

        assertNotNull(service);

        AtomicReference<MedicamentCatalogPanel> viewRef =
                new AtomicReference<>();

        AtomicReference<JFrame> frameRef = new AtomicReference<>();

        try {
            SwingUtilities.invokeAndWait(() -> {
                MedicamentCatalogPanel view = new MedicamentCatalogPanel();

                new MedicamentController(view, service);

                JFrame frame = new JFrame("Gestion des médicaments");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(view);
                frame.pack();

                viewRef.set(view);
                frameRef.set(frame);
            });

            MedicamentCatalogPanel view = viewRef.get();

            assertNotNull(view);
            assertEquals(
                    3,
                    view.getTable().getRowCount(),
                    "MedicamentCatalogPanel table should populate the 3 seeded medicaments from MySQL"
            );

        } finally {
            JFrame frame = frameRef.get();

            if (frame != null) {
                SwingUtilities.invokeAndWait(frame::dispose);
            }
        }
    }


    @Test
    @Order(4)
    void launchesSwingLoginAndWorkspaceUiCleanly() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            if (isStrictCi()) {
                throw new AssertionError(
                        "Swing UI launch test requires an X11/Xvfb display in CI, but JVM is headless");
            }
            Assumptions.assumeFalse(true, "Skipping Swing window instantiation in headless local shell");
        }

        var ctx = ApplicationContext.getInstance();
        LoginController loginController = ctx.getBean(LoginController.class);
        AuthService authService = ctx.getBean(AuthService.class);
        var auth = authService.authenticate(new AuthRequest("admin@dentalsoft.ma", "admin123"));
        assertTrue(auth.isSuccess());

        AtomicReference<LoginUI> loginRef = new AtomicReference<>();
        AtomicReference<DentalSoftWorkspaceFrame> workspaceRef = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                loginRef.set(new LoginUI(loginController));
                workspaceRef.set(new DentalSoftWorkspaceFrame(auth.getPrincipal(), authService::logout));
            });
            assertNotNull(loginRef.get());
            assertNotNull(workspaceRef.get());
        } finally {
            if (workspaceRef.get() != null) {
                SwingUtilities.invokeAndWait(() -> workspaceRef.get().dispose());
            }
            if (loginRef.get() != null) {
                SwingUtilities.invokeAndWait(() -> loginRef.get().dispose());
            }
            authService.logout();
        }
    }

    private static boolean isStrictCi() {
        return "true".equalsIgnoreCase(System.getenv("DENTALSOFT_CI"));
    }

    private static Connection openMultiQueryConnection() throws IOException, SQLException {
        Properties props = new Properties();
        try (InputStream in = ApplicationLaunchIntegrationTest.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                throw new IOException("application.properties missing on classpath");
            }
            props.load(in);
        }

        String rawUrl = envOrProp(props, "DENTALSOFT_DB_URL", "dataSource.url");
        String user = envOrProp(props, "DENTALSOFT_DB_USER", "dataSource.user");
        String pass = envOrProp(props, "DENTALSOFT_DB_PASSWORD", "dataSource.pass");

        // Connect to server root with allowMultiQueries + createDatabaseIfNotExist so schema.sql
        // can create/reset `dentalsoft` even on a brand-new MySQL instance.
        String sep = rawUrl.contains("?") ? "&" : "?";
        String multiUrl = rawUrl + sep + "createDatabaseIfNotExist=true&allowMultiQueries=true";
        return DriverManager.getConnection(multiUrl, user, pass);
    }

    private static void applySchemaScript(Connection connection) throws IOException, SQLException {
        String schemaSql;
        try (InputStream in = ApplicationLaunchIntegrationTest.class
                .getClassLoader()
                .getResourceAsStream("db/schema.sql")) {
            if (in == null) {
                throw new IOException("db/schema.sql missing on classpath");
            }
            schemaSql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(schemaSql);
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
