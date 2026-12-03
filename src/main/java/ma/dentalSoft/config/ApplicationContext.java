
package ma.dentalSoft.config;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import ma.dentalSoft.repository.api.PatientRepo;
import ma.dentalSoft.repository.api.RDVRepository;
import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.service.api.RDVService;
import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.controllers.RDVController;

public class ApplicationContext {

    private static final ApplicationContext INSTANCE =
            new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass = new HashMap<>();
    private final Map<String, Object> beans = new HashMap<>();

    private Connection connection;

    private ApplicationContext() {

        var cl = Thread.currentThread().getContextClassLoader();

        try (var configFile =
                     cl.getResourceAsStream("application.properties")) {

            if (configFile == null) {
                throw new IOException(
                        "Fichier application.properties introuvable."
                );
            }

            Properties props = new Properties();
            props.load(configFile);

            // ==========================================
            // 1. Chargement des classes Patient
            // ==========================================

            var cPatientRepo = Class.forName(
                    props.getProperty("dao.patientDao")
            );

            var cPatientService = Class.forName(
                    props.getProperty("service.patientService")
            );

            var cPatientCtr = Class.forName(
                    props.getProperty("controller.patientController")
            );

            // ==========================================
            // 2. Chargement des classes RDV
            // ==========================================

            var cRdvRepo = Class.forName(
                    props.getProperty("dao.rdvDao")
            );

            var cRdvService = Class.forName(
                    props.getProperty("service.rdvService")
            );

            var cRdvCtr = Class.forName(
                    props.getProperty("controller.rdvController")
            );

            // ==========================================
            // 3. Connexion à la base de données
            // ==========================================

            connection = JdbcConnectionFactory.createConnection(props);

            // ==========================================
            // 4. Initialisation du module Patient
            // ==========================================

            PatientRepo patientRepo =
                    instantiatePatientRepo(cPatientRepo, connection);

            PatientService patientService =
                    (PatientService) cPatientService
                            .getDeclaredConstructor(PatientRepo.class)
                            .newInstance(patientRepo);

            PatientController patientController =
                    (PatientController) cPatientCtr
                            .getDeclaredConstructor(PatientService.class)
                            .newInstance(patientService);

            // ==========================================
            // 5. Initialisation du module RDV
            // ==========================================

            RDVRepository rdvRepo =
                    instantiateRdvRepo(cRdvRepo, connection);

            RDVService rdvService =
                    (RDVService) cRdvService
                            .getDeclaredConstructor(RDVRepository.class)
                            .newInstance(rdvRepo);

            RDVController rdvController =
                    (RDVController) cRdvCtr
                            .getDeclaredConstructor(RDVService.class)
                            .newInstance(rdvService);

            // ==========================================
            // 6. Enregistrement des beans Patient
            // ==========================================

            beansByClass.put(PatientRepo.class, patientRepo);
            beansByClass.put(PatientService.class, patientService);
            beansByClass.put(PatientController.class, patientController);

            // ==========================================
            // 7. Enregistrement des beans RDV
            // ==========================================

            beansByClass.put(RDVRepository.class, rdvRepo);
            beansByClass.put(RDVService.class, rdvService);
            beansByClass.put(RDVController.class, rdvController);

            // ==========================================
            // 8. Enregistrement de la connexion
            // ==========================================

            beansByClass.put(Connection.class, connection);

            // ==========================================
            // 9. Enregistrement des beans par nom
            // ==========================================

            beans.put("connection", connection);

            beans.put("patientRepo", patientRepo);
            beans.put("patientService", patientService);
            beans.put("patientController", patientController);

            beans.put("rdvRepo", rdvRepo);
            beans.put("rdvService", rdvService);
            beans.put("rdvController", rdvController);

            // ==========================================
            // 10. Fermeture automatique de la connexion
            // ==========================================

            Runtime.getRuntime().addShutdownHook(
                    new Thread(this::closeConnection)
            );

        } catch (IOException e) {

            System.err.println(
                    "Erreur de lecture de la configuration : "
                            + e.getMessage()
            );

        } catch (ClassNotFoundException e) {

            System.err.println(
                    "Classe introuvable : " + e.getMessage()
            );

        } catch (Exception e) {

            System.err.println(
                    "Erreur d'initialisation : " + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    // ==========================================
    // Méthode d'initialisation du PatientRepo
    // ==========================================

    private static PatientRepo instantiatePatientRepo(
            Class<?> repoClass,
            Connection connection
    ) throws ReflectiveOperationException {

        return (PatientRepo) repoClass
                .getDeclaredConstructor(Connection.class)
                .newInstance(connection);
    }

    // ==========================================
    // Méthode d'initialisation du RDVRepository
    // ==========================================

    private static RDVRepository instantiateRdvRepo(
            Class<?> repoClass,
            Connection connection
    ) throws ReflectiveOperationException {

        return (RDVRepository) repoClass
                .getDeclaredConstructor(Connection.class)
                .newInstance(connection);
    }

    // ==========================================
    // Accès au singleton ApplicationContext
    // ==========================================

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

            System.err.println(
                    "Erreur lors de la fermeture JDBC : "
                            + e.getMessage()
            );
        }
    }
}
