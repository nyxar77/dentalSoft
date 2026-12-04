
package ma.dentalSoft.config;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import ma.dentalSoft.repository.api.PatientRepo;
import ma.dentalSoft.repository.api.RDVRepository;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;

import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.service.api.RDVService;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.api.ConsultationService;

import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.controllers.RDVController;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;

/**
 * Conteneur IoC (Factory / Singleton)
 * Instancie les composants par réflexion.
 */
public class ApplicationContext {

    private static final ApplicationContext INSTANCE =
            new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass =
            new HashMap<>();

    private final Map<String, Object> beans =
            new HashMap<>();

    private Connection connection;

    // ==========================================
    // Constructeur privé
    // ==========================================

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

            Class<?> cPatientRepo = Class.forName(
                    props.getProperty("dao.patientDao")
            );

            Class<?> cPatientService = Class.forName(
                    props.getProperty("service.patientService")
            );

            Class<?> cPatientCtr = Class.forName(
                    props.getProperty("controller.patientController")
            );

            // ==========================================
            // 2. Chargement des classes RDV
            // ==========================================

            Class<?> cRdvRepo = Class.forName(
                    props.getProperty("dao.rdvDao")
            );

            Class<?> cRdvService = Class.forName(
                    props.getProperty("service.rdvService")
            );

            Class<?> cRdvCtr = Class.forName(
                    props.getProperty("controller.rdvController")
            );

            // ==========================================
            // 3. Chargement des classes Acte
            // ==========================================

            Class<?> cActeRepo = Class.forName(
                    props.getProperty("dao.acteDao")
            );

            Class<?> cActeService = Class.forName(
                    props.getProperty("service.acteService")
            );

            Class<?> cActeCtr = Class.forName(
                    props.getProperty("controller.acteController")
            );

            // ==========================================
            // 4. Chargement des classes Consultation
            // ==========================================

            Class<?> cLigneRepo = Class.forName(
                    props.getProperty("dao.ligneConsultationDao")
            );

            Class<?> cConsultationRepo = Class.forName(
                    props.getProperty("dao.consultationDao")
            );

            Class<?> cConsultationService = Class.forName(
                    props.getProperty("service.consultationService")
            );

            Class<?> cConsultationCtr = Class.forName(
                    props.getProperty("controller.consultationController")
            );

            // ==========================================
            // 5. Connexion à la base de données
            // ==========================================

            connection =
                    JdbcConnectionFactory.createConnection(props);

            // ==========================================
            // 6. Initialisation du module Patient
            // ==========================================

            PatientRepo patientRepo =
                    instantiateRepo(cPatientRepo, connection);

            PatientService patientService =
                    (PatientService) cPatientService
                            .getDeclaredConstructor(PatientRepo.class)
                            .newInstance(patientRepo);

            PatientController patientController =
                    (PatientController) cPatientCtr
                            .getDeclaredConstructor(PatientService.class)
                            .newInstance(patientService);

            // ==========================================
            // 7. Initialisation du module RDV
            // ==========================================

            RDVRepository rdvRepo =
                    instantiateRepo(cRdvRepo, connection);

            RDVService rdvService =
                    (RDVService) cRdvService
                            .getDeclaredConstructor(RDVRepository.class)
                            .newInstance(rdvRepo);

            RDVController rdvController =
                    (RDVController) cRdvCtr
                            .getDeclaredConstructor(RDVService.class)
                            .newInstance(rdvService);

            // ==========================================
            // 8. Initialisation du module Acte
            // ==========================================

            ActeRepo acteRepo =
                    (ActeRepo) cActeRepo
                            .getDeclaredConstructor(Connection.class)
                            .newInstance(connection);

            ActeService acteService =
                    (ActeService) cActeService
                            .getDeclaredConstructor(ActeRepo.class)
                            .newInstance(acteRepo);

            ActeController acteController =
                    (ActeController) cActeCtr
                            .getDeclaredConstructor(ActeService.class)
                            .newInstance(acteService);

            // ==========================================
            // 9. Initialisation du module Consultation
            // ==========================================

            LigneConsultationRepo ligneRepo =
                    (LigneConsultationRepo) cLigneRepo
                            .getDeclaredConstructor(
                                    Connection.class,
                                    ActeRepo.class
                            )
                            .newInstance(connection, acteRepo);

            ConsultationRepo consultationRepo =
                    (ConsultationRepo) cConsultationRepo
                            .getDeclaredConstructor(
                                    Connection.class,
                                    LigneConsultationRepo.class
                            )
                            .newInstance(connection, ligneRepo);

            ConsultationService consultationService =
                    (ConsultationService) cConsultationService
                            .getDeclaredConstructor(
                                    ConsultationRepo.class,
                                    LigneConsultationRepo.class,
                                    ActeRepo.class
                            )
                            .newInstance(
                                    consultationRepo,
                                    ligneRepo,
                                    acteRepo
                            );

            ConsultationController consultationController =
                    (ConsultationController) cConsultationCtr
                            .getDeclaredConstructor(
                                    ConsultationService.class
                            )
                            .newInstance(consultationService);

            // ==========================================
            // 10. Enregistrement des beans Patient
            // ==========================================

            registerBean(
                    PatientRepo.class,
                    "patientRepo",
                    patientRepo
            );

            registerBean(
                    PatientService.class,
                    "patientService",
                    patientService
            );

            registerBean(
                    PatientController.class,
                    "patientController",
                    patientController
            );

            // ==========================================
            // 11. Enregistrement des beans RDV
            // ==========================================

            registerBean(
                    RDVRepository.class,
                    "rdvRepo",
                    rdvRepo
            );

            registerBean(
                    RDVService.class,
                    "rdvService",
                    rdvService
            );

            registerBean(
                    RDVController.class,
                    "rdvController",
                    rdvController
            );

            // ==========================================
            // 12. Enregistrement des beans Acte
            // ==========================================

            registerBean(
                    ActeRepo.class,
                    "acteRepo",
                    acteRepo
            );

            registerBean(
                    ActeService.class,
                    "acteService",
                    acteService
            );

            registerBean(
                    ActeController.class,
                    "acteController",
                    acteController
            );

            // ==========================================
            // 13. Enregistrement des beans Consultation
            // ==========================================

            registerBean(
                    LigneConsultationRepo.class,
                    "ligneConsultationRepo",
                    ligneRepo
            );

            registerBean(
                    ConsultationRepo.class,
                    "consultationRepo",
                    consultationRepo
            );

            registerBean(
                    ConsultationService.class,
                    "consultationService",
                    consultationService
            );

            registerBean(
                    ConsultationController.class,
                    "consultationController",
                    consultationController
            );

            // ==========================================
            // 14. Enregistrement de la connexion
            // ==========================================

            registerBean(
                    Connection.class,
                    "connection",
                    connection
            );

            // ==========================================
            // 15. Fermeture automatique de la connexion
            // ==========================================

            Runtime.getRuntime().addShutdownHook(
                    new Thread(this::closeConnection)
            );

        } catch (Exception e) {

            System.err.println(
                    "Erreur d'initialisation ApplicationContext : "
                            + e.getMessage()
            );

            e.printStackTrace();

            throw new IllegalStateException(
                    "Impossible d'initialiser ApplicationContext",
                    e
            );
        }
    }

    // ==========================================
    // Méthode générique d'enregistrement
    // ==========================================

    private <T> void registerBean(
            Class<T> beanClass,
            String beanName,
            T instance
    ) {

        beansByClass.put(beanClass, instance);
        beans.put(beanName, instance);
    }

    // ==========================================
    // Initialisation des repositories
    // ==========================================

    private static <T> T instantiateRepo(
            Class<?> repoClass,
            Connection connection
    ) throws ReflectiveOperationException {

        return (T) repoClass
                .getDeclaredConstructor(Connection.class)
                .newInstance(connection);
    }

    // ==========================================
    // Accès au Singleton ApplicationContext
    // ==========================================

    public static ApplicationContext getInstance() {
        return INSTANCE;
    }

    // ==========================================
    // Récupération des beans par classe
    // ==========================================

    public <T> T getBean(Class<T> beanClass) {

        return beanClass.cast(
                beansByClass.get(beanClass)
        );
    }

    // ==========================================
    // Récupération des beans par nom
    // ==========================================

    public Object getBean(String beanName) {

        return beans.get(beanName);
    }

    // ==========================================
    // Fermeture de la connexion JDBC
    // ==========================================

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
