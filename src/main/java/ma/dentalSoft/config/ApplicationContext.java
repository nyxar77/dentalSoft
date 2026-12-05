package ma.dentalSoft.config;

import java.io.IOException;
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
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.api.ConsultationService;
import ma.dentalSoft.service.api.FactureService;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.service.api.UserService;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.controllers.FactureController;
import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.controllers.UserController;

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

            connection = JdbcConnectionFactory.createConnection(props);

            // ---- Module Patient ----
            var cPatientRepo = Class.forName(props.getProperty("dao.patientDao"));
            var cPatientService = Class.forName(props.getProperty("service.patientService"));
            var cPatientCtr = Class.forName(props.getProperty("controller.patientController"));

            PatientRepo repo = instantiateRepo(cPatientRepo, connection);
            PatientService service = (PatientService) cPatientService
                    .getDeclaredConstructor(PatientRepo.class)
                    .newInstance(repo);
            PatientController controller = (PatientController) cPatientCtr
                    .getDeclaredConstructor(PatientService.class)
                    .newInstance(service);

            // ---- Module Utilisateurs (Personne 1) ----
            UserRepo userRepo = (UserRepo) Class.forName(props.getProperty("dao.userDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            UserService userService = (UserService) Class.forName(props.getProperty("service.userService"))
                    .getDeclaredConstructor(UserRepo.class)
                    .newInstance(userRepo);
            UserController userController = (UserController) Class.forName(props.getProperty("controller.userController"))
                    .getDeclaredConstructor(UserService.class)
                    .newInstance(userService);

            // ---- Module Facturation (Personne 2) ----
            FactureRepo factureRepo = (FactureRepo) Class.forName(props.getProperty("dao.factureDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            FactureService factureService = (FactureService) Class.forName(props.getProperty("service.factureService"))
                    .getDeclaredConstructor(FactureRepo.class)
                    .newInstance(factureRepo);
            FactureController factureController = (FactureController) Class.forName(
                            props.getProperty("controller.factureController"))
                    .getDeclaredConstructor(FactureService.class)
                    .newInstance(factureService);

            // ---- Module Consultations & Catalogue des Actes (Personne 5) ----
            ActeRepo acteRepo = (ActeRepo) Class.forName(props.getProperty("dao.acteDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            LigneConsultationRepo ligneRepo = (LigneConsultationRepo) Class.forName(
                            props.getProperty("dao.ligneConsultationDao"))
                    .getDeclaredConstructor(Connection.class, ActeRepo.class)
                    .newInstance(connection, acteRepo);
            ConsultationRepo consultationRepo = (ConsultationRepo) Class.forName(
                            props.getProperty("dao.consultationDao"))
                    .getDeclaredConstructor(Connection.class, LigneConsultationRepo.class)
                    .newInstance(connection, ligneRepo);
            ActeService acteService = (ActeService) Class.forName(props.getProperty("service.acteService"))
                    .getDeclaredConstructor(ActeRepo.class)
                    .newInstance(acteRepo);
            ConsultationService consultationService = (ConsultationService) Class.forName(
                            props.getProperty("service.consultationService"))
                    .getDeclaredConstructor(ConsultationRepo.class, LigneConsultationRepo.class, ActeRepo.class)
                    .newInstance(consultationRepo, ligneRepo, acteRepo);
            ActeController acteController = (ActeController) Class.forName(props.getProperty("controller.acteController"))
                    .getDeclaredConstructor(ActeService.class)
                    .newInstance(acteService);
            ConsultationController consultationController = (ConsultationController) Class.forName(
                            props.getProperty("controller.consultationController"))
                    .getDeclaredConstructor(ConsultationService.class)
                    .newInstance(consultationService);

            // ---- Module Médicaments (Personne 6) ----
            MedicamentRepo medicamentRepo = (MedicamentRepo) Class.forName(props.getProperty("dao.medicamentDao"))
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            MedicamentService medicamentService = (MedicamentService) Class.forName(
                            props.getProperty("service.medicamentService"))
                    .getDeclaredConstructor(MedicamentRepo.class)
                    .newInstance(medicamentRepo);

            beansByClass.put(Connection.class, connection);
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
            beansByClass.put(MedicamentRepo.class, medicamentRepo);
            beansByClass.put(MedicamentService.class, medicamentService);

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
