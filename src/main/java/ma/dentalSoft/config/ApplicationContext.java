package ma.dentalSoft.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.FactureRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.repository.api.MedicamentRepo;
import ma.dentalSoft.repository.api.PatientRepo;
import ma.dentalSoft.repository.api.RDVRepo;
import ma.dentalSoft.repository.api.RDVRepository;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.api.ConsultationService;
import ma.dentalSoft.service.api.DisponibiliteService;
import ma.dentalSoft.service.api.FactureService;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.service.api.RDVService;
import ma.dentalSoft.service.api.UserService;
import ma.dentalSoft.service.impl.DisponibiliteServiceImpl;
import ma.dentalSoft.service.security.api.AuthService;
import ma.dentalSoft.repository.api.PrescriptionRepo;
import ma.dentalSoft.service.api.PrescriptionService;
import ma.dentalSoft.service.security.api.LoginFormValidator;
import ma.dentalSoft.service.security.api.PasswordEncoder;
import ma.dentalSoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalSoft.shared.consoleLog.ConsoleLogger;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.controllers.DisponibiliteController;
import ma.dentalSoft.ui.controllers.FactureController;
import ma.dentalSoft.ui.controllers.LoginController;
import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.controllers.RDVController;
import ma.dentalSoft.ui.controllers.UserController;
import ma.dentalSoft.repository.api.OrdonnanceRepo;
import ma.dentalSoft.service.api.OrdonnanceService;
import ma.dentalSoft.repository.api.CertificatRepo;
import ma.dentalSoft.service.api.CertificatService;

/**
 * Conteneur IoC (Factory / Singleton) qui instancie les composants par réflexion
 * et charge la configuration externe ou embarquée.
 */
public class ApplicationContext {

    private static final String CONFIG_PROPERTY = "dentalsoft.config";
    private static final String CONFIG_FILE = "application.properties";

    private static final ApplicationContext INSTANCE = new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass = new HashMap<>();
    private final Map<String, Object> beans = new HashMap<>();

    private Connection connection;
    private String initializationError;

    private ApplicationContext() {
        try {
            Properties props = new Properties();
            try (InputStream configFile = openConfiguration()) {
                props.load(configFile);
            }

            connection = JdbcConnectionFactory.createConnection(props);
            JdbcTransactionManager transactionManager = null;
            if (connection != null) {
                DatabaseInitializer.initializeIfEmpty(connection);
                transactionManager = new JdbcTransactionManager(connection);
            } else {
                initializationError = "Impossible d'établir la connexion JDBC MySQL.";
            }

            // ---- Module Patient ----
            var cPatientRepo = Class.forName(requiredProperty(props, "dao.patientDao"));
            var cPatientService = Class.forName(requiredProperty(props, "service.patientService"));
            var cPatientCtr = Class.forName(requiredProperty(props, "controller.patientController"));

            PatientRepo repo = instantiateRepo(cPatientRepo, connection);
            PatientService service = (PatientService) cPatientService
                    .getDeclaredConstructor(PatientRepo.class)
                    .newInstance(repo);
            PatientController controller = (PatientController) cPatientCtr
                    .getDeclaredConstructor(PatientService.class)
                    .newInstance(service);

            // ---- Encodeur de mots de passe (partagé Authentification & Utilisateurs) ----
            PasswordEncoder passwordEncoder = (PasswordEncoder) Class.forName(
                            requiredProperty(props, "service.passwordEncoder"))
                    .getDeclaredConstructor()
                    .newInstance();

            // ---- Module Utilisateurs (Personne 1) ----
            UserRepo userRepo = (UserRepo) Class.forName(requiredProperty(props, "dao.userDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            UserService userService = (UserService) Class.forName(requiredProperty(props, "service.userService"))
                    .getDeclaredConstructor(UserRepo.class, PasswordEncoder.class)
                    .newInstance(userRepo, passwordEncoder);
            UserController userController = (UserController) Class.forName(
                            requiredProperty(props, "controller.userController"))
                    .getDeclaredConstructor(UserService.class)
                    .newInstance(userService);

            // ---- Module Consultations & Catalogue des Actes (Personne 5) ----
            ActeRepo acteRepo = (ActeRepo) Class.forName(requiredProperty(props, "dao.acteDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            LigneConsultationRepo ligneRepo = (LigneConsultationRepo) Class.forName(
                            requiredProperty(props, "dao.ligneConsultationDao"))
                    .getDeclaredConstructor(Connection.class, ActeRepo.class)
                    .newInstance(connection, acteRepo);
            ConsultationRepo consultationRepo = (ConsultationRepo) Class.forName(
                            requiredProperty(props, "dao.consultationDao"))
                    .getDeclaredConstructor(Connection.class, LigneConsultationRepo.class)
                    .newInstance(connection, ligneRepo);
            ActeService acteService = (ActeService) Class.forName(requiredProperty(props, "service.acteService"))
                    .getDeclaredConstructor(ActeRepo.class)
                    .newInstance(acteRepo);
            // Repo RDV partagé : module Consultation (RDVRepo) + module Rendez-vous (RDVRepository)
            RDVRepo rdvRepo = instantiateRepo(Class.forName(requiredProperty(props, "dao.rdvDao")), connection);
            ConsultationService consultationService = (ConsultationService) Class.forName(
                            requiredProperty(props, "service.consultationService"))
                    .getDeclaredConstructor(
                            ConsultationRepo.class, LigneConsultationRepo.class, ActeRepo.class,
                            RDVRepo.class, Connection.class)
                    .newInstance(consultationRepo, ligneRepo, acteRepo, rdvRepo, connection);
            ActeController acteController = (ActeController) Class.forName(
                            requiredProperty(props, "controller.acteController"))
                    .getDeclaredConstructor(ActeService.class)
                    .newInstance(acteService);
            ConsultationController consultationController = (ConsultationController) Class.forName(
                            requiredProperty(props, "controller.consultationController"))
                    .getDeclaredConstructor(ConsultationService.class)
                    .newInstance(consultationService);

            // ---- Module Facturation, Paiements & Caisse (Personne 2) ----
            FactureRepo factureRepo = (FactureRepo) Class.forName(requiredProperty(props, "dao.factureDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            FactureService factureService = (FactureService) Class.forName(
                            requiredProperty(props, "service.factureService"))
                    .getDeclaredConstructor(
                            FactureRepo.class,
                            ConsultationRepo.class,
                            LigneConsultationRepo.class,
                            PatientRepo.class,
                            JdbcTransactionManager.class)
                    .newInstance(factureRepo, consultationRepo, ligneRepo, repo, transactionManager);
            FactureController factureController = (FactureController) Class.forName(
                            requiredProperty(props, "controller.factureController"))
                    .getDeclaredConstructor(FactureService.class)
                    .newInstance(factureService);

            // ---- Module Rendez-vous & Disponibilités (Omar) ----
            var cRdvService = Class.forName(requiredProperty(props, "service.rdvService"));
            var cRdvCtr = Class.forName(requiredProperty(props, "controller.rdvController"));

            DisponibiliteService disponibiliteService = new DisponibiliteServiceImpl(rdvRepo);
            RDVService rdvService = (RDVService) cRdvService
                    .getDeclaredConstructor(RDVRepository.class, DisponibiliteService.class)
                    .newInstance(rdvRepo, disponibiliteService);
            RDVController rdvController = (RDVController) cRdvCtr
                    .getDeclaredConstructor(RDVService.class)
                    .newInstance(rdvService);
            DisponibiliteController disponibiliteController =
                    new DisponibiliteController(disponibiliteService);

            // ---- Module Médicaments (Personne 6) ----
            MedicamentRepo medicamentRepo = (MedicamentRepo) Class.forName(
                            requiredProperty(props, "dao.medicamentDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            MedicamentService medicamentService = (MedicamentService) Class.forName(
                            requiredProperty(props, "service.medicamentService"))
                    .getDeclaredConstructor(MedicamentRepo.class)
                    .newInstance(medicamentRepo);

            OrdonnanceRepo ordonnanceRepo = (OrdonnanceRepo) Class.forName(
                            requiredProperty(props, "dao.ordonnanceDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);

            OrdonnanceService ordonnanceService = (OrdonnanceService) Class.forName(
                            requiredProperty(props, "service.ordonnanceService"))
                    .getDeclaredConstructor(OrdonnanceRepo.class)
                    .newInstance(ordonnanceRepo);
            PrescriptionRepo prescriptionRepo = (PrescriptionRepo) Class.forName(
                            requiredProperty(props, "dao.prescriptionDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);

            PrescriptionService prescriptionService = (PrescriptionService) Class.forName(
                            requiredProperty(props, "service.prescriptionService"))
                    .getDeclaredConstructor(PrescriptionRepo.class)
                    .newInstance(prescriptionRepo);

            CertificatRepo certificatRepo = (CertificatRepo) Class.forName(
                            requiredProperty(props, "dao.certificatDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);

            CertificatService certificatService = (CertificatService) Class.forName(
                            requiredProperty(props, "service.certificatService"))
                    .getDeclaredConstructor(CertificatRepo.class)
                    .newInstance(certificatRepo);
            // ---- Module Authentification & Sécurité ----
            LoginFormValidator loginFormValidator = (LoginFormValidator) Class.forName(
                            requiredProperty(props, "service.loginFormValidator"))
                    .getDeclaredConstructor()
                    .newInstance();
            AuthService authService = (AuthService) Class.forName(requiredProperty(props, "service.authService"))
                    .getDeclaredConstructor(UserRepo.class, LoginFormValidator.class, PasswordEncoder.class)
                    .newInstance(userRepo, loginFormValidator, passwordEncoder);
            LoginController loginController = (LoginController) Class.forName(
                            requiredProperty(props, "controller.loginController"))
                    .getDeclaredConstructor(AuthService.class)
                    .newInstance(authService);

            // ---- Enregistrement des beans ----
            beansByClass.put(Connection.class, connection);
            if (transactionManager != null) {
                beansByClass.put(JdbcTransactionManager.class, transactionManager);
            }

            beansByClass.put(PatientRepo.class, repo);
            beansByClass.put(PatientService.class, service);
            beansByClass.put(PatientController.class, controller);
            beansByClass.put(UserRepo.class, userRepo);
            beansByClass.put(UserService.class, userService);
            beansByClass.put(UserController.class, userController);
            beansByClass.put(FactureRepo.class, factureRepo);
            beansByClass.put(FactureService.class, factureService);
            beansByClass.put(FactureController.class, factureController);
            beansByClass.put(ActeRepo.class, acteRepo);
            beansByClass.put(LigneConsultationRepo.class, ligneRepo);
            beansByClass.put(ConsultationRepo.class, consultationRepo);
            beansByClass.put(ActeService.class, acteService);
            beansByClass.put(ConsultationService.class, consultationService);
            beansByClass.put(ActeController.class, acteController);
            beansByClass.put(ConsultationController.class, consultationController);
            beansByClass.put(RDVRepo.class, rdvRepo);
            beansByClass.put(RDVRepository.class, rdvRepo);
            beansByClass.put(RDVService.class, rdvService);
            beansByClass.put(RDVController.class, rdvController);
            beansByClass.put(DisponibiliteService.class, disponibiliteService);
            beansByClass.put(DisponibiliteController.class, disponibiliteController);
            beansByClass.put(MedicamentRepo.class, medicamentRepo);
            beansByClass.put(MedicamentService.class, medicamentService);
            beansByClass.put(OrdonnanceRepo.class, ordonnanceRepo);
            beansByClass.put(OrdonnanceService.class, ordonnanceService);
            beansByClass.put(PrescriptionRepo.class, prescriptionRepo);
            beansByClass.put(PrescriptionService.class, prescriptionService);
            beansByClass.put(CertificatRepo.class, certificatRepo);
            beansByClass.put(CertificatService.class, certificatService);
            beansByClass.put(LoginFormValidator.class, loginFormValidator);
            beansByClass.put(PasswordEncoder.class, passwordEncoder);
            beansByClass.put(AuthService.class, authService);
            beansByClass.put(LoginController.class, loginController);

            beans.put("connection", connection);
            beans.put("repo", repo);
            beans.put("service", service);
            beans.put("controller", controller);

            Runtime.getRuntime().addShutdownHook(new Thread(this::closeConnection));
        } catch (IOException e) {
            failInitialization("Lecture de application.properties impossible : " + e.getMessage(), e);
        } catch (ClassNotFoundException e) {
            failInitialization("Classe introuvable dans application.properties : " + e.getMessage(), e);
        } catch (NoSuchMethodException e) {
            failInitialization("Constructeur attendu introuvable : " + e.getMessage(), e);
        } catch (InstantiationException e) {
            failInitialization("Impossible d'instancier un composant : " + e.getMessage(), e);
        } catch (IllegalStateException e) {
            failInitialization(e.getMessage(), e);
        } catch (Exception e) {
            Throwable cause = rootCause(e);
            String message = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
            failInitialization(message, cause);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T instantiateRepo(
            Class<?> repoClass,
            Connection connection
    ) throws ReflectiveOperationException {

        return (T) repoClass
                .getDeclaredConstructor(Connection.class)
                .newInstance(connection);
    }

    public static ApplicationContext getInstance() {
        return INSTANCE;
    }

    public <T> T getBean(Class<T> beanClass) {
        return beanClass.cast(beansByClass.get(beanClass));
    }

    public Object getBean(String beanName) {
        return beans.get(beanName);
    }

    public boolean isReady() {
        return initializationError == null
                && connection != null
                && beansByClass.containsKey(LoginController.class);
    }

    public String getInitializationError() {
        return initializationError;
    }

    private static String requiredProperty(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Propriété obligatoire absente ou vide dans application.properties : " + key);
        }
        return value.trim();
    }

    private void failInitialization(String message, Throwable error) {
        initializationError = message;
        ConsoleLogger.error("Échec du démarrage de DentalSoft : " + message, error);
        closeConnection();
        beansByClass.clear();
        beans.clear();
    }

    private static Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    /**
     * Recherche la configuration externe (-Ddentalsoft.config, répertoire courant,
     * répertoire du JAR), puis retombe sur le classpath embarqué.
     */
    private static InputStream openConfiguration() throws IOException {
        String configuredPath = System.getProperty(CONFIG_PROPERTY);
        if (configuredPath != null && !configuredPath.isBlank()) {
            Path path = Path.of(configuredPath).toAbsolutePath().normalize();
            if (!Files.isRegularFile(path)) {
                throw new IOException("Le fichier indiqué par -D" + CONFIG_PROPERTY + " est introuvable : " + path);
            }
            return Files.newInputStream(path);
        }

        Path workingDirectoryFile = Path.of(CONFIG_FILE).toAbsolutePath().normalize();
        if (Files.isRegularFile(workingDirectoryFile)) {
            return Files.newInputStream(workingDirectoryFile);
        }

        try {
            Path applicationLocation = Path.of(ApplicationContext.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            Path applicationDirectory = Files.isDirectory(applicationLocation)
                    ? applicationLocation
                    : applicationLocation.getParent();
            if (applicationDirectory != null) {
                Path jarDirectoryFile = applicationDirectory.resolve(CONFIG_FILE).normalize();
                if (Files.isRegularFile(jarDirectoryFile)) {
                    return Files.newInputStream(jarDirectoryFile);
                }
            }
        } catch (Exception ignored) {
            // Poursuite de la recherche sur le classpath.
        }

        InputStream classpathStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream(CONFIG_FILE);
        if (classpathStream != null) {
            return classpathStream;
        }

        throw new IOException("Fichier " + CONFIG_FILE + " introuvable (externe ou classpath).");
    }

    private void closeConnection() {
        if (connection == null) {
            return;
        }

        try {
            if (!connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            ConsoleLogger.error("Error while closing JDBC connection", e);
        }
    }
}