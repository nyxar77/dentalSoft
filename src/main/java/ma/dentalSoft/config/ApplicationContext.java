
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
import ma.dentalSoft.service.api.DisponibiliteService;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.api.ConsultationService;

import ma.dentalSoft.service.impl.DisponibiliteServiceImpl;

import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.controllers.RDVController;
import ma.dentalSoft.ui.controllers.DisponibiliteController;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;

public class ApplicationContext {

    private static final ApplicationContext INSTANCE =
            new ApplicationContext();

    private final Map<Class<?>, Object> beansByClass =
            new HashMap<>();

    private final Map<String, Object> beans =
            new HashMap<>();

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



            Class<?> cPatientRepo = Class.forName(
                    props.getProperty("dao.patientDao")
            );

            Class<?> cPatientService = Class.forName(
                    props.getProperty("service.patientService")
            );

            Class<?> cPatientCtr = Class.forName(
                    props.getProperty("controller.patientController")
            );



            Class<?> cRdvRepo = Class.forName(
                    props.getProperty("dao.rdvDao")
            );

            Class<?> cRdvService = Class.forName(
                    props.getProperty("service.rdvService")
            );

            Class<?> cRdvCtr = Class.forName(
                    props.getProperty("controller.rdvController")
            );



            Class<?> cActeRepo = Class.forName(
                    props.getProperty("dao.acteDao")
            );

            Class<?> cActeService = Class.forName(
                    props.getProperty("service.acteService")
            );

            Class<?> cActeCtr = Class.forName(
                    props.getProperty("controller.acteController")
            );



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



            connection =
                    JdbcConnectionFactory.createConnection(props);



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



            RDVRepository rdvRepo =
                    instantiateRepo(cRdvRepo, connection);

            DisponibiliteService disponibiliteService =
                    new DisponibiliteServiceImpl(rdvRepo);

            RDVService rdvService =
                    (RDVService) cRdvService
                            .getDeclaredConstructor(
                                    RDVRepository.class,
                                    DisponibiliteService.class
                            )
                            .newInstance(
                                    rdvRepo,
                                    disponibiliteService
                            );

            RDVController rdvController =
                    (RDVController) cRdvCtr
                            .getDeclaredConstructor(RDVService.class)
                            .newInstance(rdvService);

            DisponibiliteController disponibiliteController =
                    new DisponibiliteController(disponibiliteService);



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



            registerBean(
                    DisponibiliteService.class,
                    "disponibiliteService",
                    disponibiliteService
            );

            registerBean(
                    DisponibiliteController.class,
                    "disponibiliteController",
                    disponibiliteController
            );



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



            registerBean(
                    Connection.class,
                    "connection",
                    connection
            );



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



    private <T> void registerBean(
            Class<T> beanClass,
            String beanName,
            T instance
    ) {

        beansByClass.put(beanClass, instance);
        beans.put(beanName, instance);
    }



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

        return beanClass.cast(
                beansByClass.get(beanClass)
        );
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
