package ma.dentalSoft.config;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import ma.dentalSoft.repository.api.PatientRepo;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.repository.api.RDVRepo;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.api.ConsultationService;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.ui.controllers.PatientController;

/**
 * Conteneur IoC (Factory / Singleton) qui instancie les composants par réflexion.
 */
public class ApplicationContext {

    private static final ApplicationContext INSTANCE = new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass = new HashMap<>();
    private final Map<String, Object> beans = new HashMap<>();
    private Connection connection;

    private ApplicationContext() {
        var cl = Thread.currentThread().getContextClassLoader();
        try (var configFile = cl.getResourceAsStream("application.properties")) {
            if (configFile == null) {
                throw new IOException("Fichier application.properties introuvable dans le classpath");
            }

            Properties props = new Properties();
            props.load(configFile);

            var patientRepoClassName = props.getProperty("dao.patientDao");
            var patientServiceClassName = props.getProperty("service.patientService");
            var patientControllerClassName = props.getProperty("controller.patientController");

            var cPatientRepo = Class.forName(patientRepoClassName);
            var cPatientService = Class.forName(patientServiceClassName);
            var cPatientCtr = Class.forName(patientControllerClassName);

            var acteRepoClassName = props.getProperty("dao.acteDao");
            var ligneRepoClassName = props.getProperty("dao.ligneConsultationDao");
            var consultationRepoClassName = props.getProperty("dao.consultationDao");
            var rdvRepoClassName = props.getProperty("dao.rdvDao");
            var acteServiceClassName = props.getProperty("service.acteService");
            var consultationServiceClassName = props.getProperty("service.consultationService");
            var acteControllerClassName = props.getProperty("controller.acteController");
            var consultationControllerClassName = props.getProperty("controller.consultationController");

            connection = JdbcConnectionFactory.createConnection(props);

            PatientRepo repo = instantiateRepo(cPatientRepo, connection);
            PatientService service = (PatientService) cPatientService
                    .getDeclaredConstructor(PatientRepo.class)
                    .newInstance(repo);
            PatientController controller = (PatientController) cPatientCtr
                    .getDeclaredConstructor(PatientService.class)
                    .newInstance(service);

            // ---- Module Consultations & Catalogue des Actes ----
            ActeRepo acteRepo = (ActeRepo) Class.forName(acteRepoClassName)
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            LigneConsultationRepo ligneRepo = (LigneConsultationRepo) Class.forName(ligneRepoClassName)
                    .getDeclaredConstructor(Connection.class, ActeRepo.class)
                    .newInstance(connection, acteRepo);
            ConsultationRepo consultationRepo = (ConsultationRepo) Class.forName(consultationRepoClassName)
                    .getDeclaredConstructor(Connection.class, LigneConsultationRepo.class)
                    .newInstance(connection, ligneRepo);
            RDVRepo rdvRepo = (RDVRepo) Class.forName(rdvRepoClassName)
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            ActeService acteService = (ActeService) Class.forName(acteServiceClassName)
                    .getDeclaredConstructor(ActeRepo.class)
                    .newInstance(acteRepo);
            ConsultationService consultationService = (ConsultationService) Class.forName(consultationServiceClassName)
                    .getDeclaredConstructor(ConsultationRepo.class, LigneConsultationRepo.class, ActeRepo.class, RDVRepo.class, Connection.class)
                    .newInstance(consultationRepo, ligneRepo, acteRepo, rdvRepo, connection);
            ActeController acteController = (ActeController) Class.forName(acteControllerClassName)
                    .getDeclaredConstructor(ActeService.class)
                    .newInstance(acteService);
            ConsultationController consultationController = (ConsultationController) Class.forName(consultationControllerClassName)
                    .getDeclaredConstructor(ConsultationService.class)
                    .newInstance(consultationService);

            beansByClass.put(Connection.class, connection);
            beansByClass.put(ActeRepo.class, acteRepo);
            beansByClass.put(LigneConsultationRepo.class, ligneRepo);
            beansByClass.put(ConsultationRepo.class, consultationRepo);
            beansByClass.put(RDVRepo.class, rdvRepo);
            beansByClass.put(ActeService.class, acteService);
            beansByClass.put(ConsultationService.class, consultationService);
            beansByClass.put(ActeController.class, acteController);
            beansByClass.put(ConsultationController.class, consultationController);
            beansByClass.put(PatientRepo.class, repo);
            beansByClass.put(PatientService.class, service);
            beansByClass.put(PatientController.class, controller);

            beans.put("connection", connection);
            beans.put("repo", repo);
            beans.put("service", service);
            beans.put("controller", controller);

            Runtime.getRuntime().addShutdownHook(new Thread(this::closeConnection));
        } catch (IOException e) {
            System.err.println("Error loading data from properties file : " + e.getMessage());
        } catch (ClassNotFoundException e) {
            System.err.println("Error while loading Class (Class Name may be wrong) : " + e.getMessage());
        } catch (NoSuchMethodException e) {
            System.err.println("Error while calling Constructor : " + e.getMessage());
        } catch (InstantiationException e) {
            System.err.println("Error while creating instance : " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Error : " + e.getMessage());
        }
    }

    private static PatientRepo instantiateRepo(Class<?> repoClass, Connection connection)
            throws ReflectiveOperationException {
        try {
            return (PatientRepo) repoClass
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
        } catch (NoSuchMethodException ignored) {
            return (PatientRepo) repoClass
                    .getDeclaredConstructor()
                    .newInstance();
        }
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

    private void closeConnection() {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Error while closing JDBC connection : " + e.getMessage());
        }
    }
}
