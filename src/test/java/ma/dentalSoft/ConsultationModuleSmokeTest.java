package ma.dentalSoft;

import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Properties;
import ma.dentalSoft.config.JdbcConnectionFactory;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.repository.jdbcMySql.ActeRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.ConsultationRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.LigneConsultationRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.RDVRepoImpl;
import ma.dentalSoft.service.impl.ActeServiceImpl;
import ma.dentalSoft.service.impl.ConsultationServiceImpl;

public class ConsultationModuleSmokeTest {

    public static void main(String[] args) throws Exception {
        Properties props = new Properties();
        try (InputStream in = ConsultationModuleSmokeTest.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                System.err.println("application.properties introuvable — arrêt du smoke test");
                return;
            }
            props.load(in);
        }

        Connection connection = JdbcConnectionFactory.createConnection(props);
        if (connection == null) {
            System.err.println("Impossible d'exécuter le smoke test : MySQL non connecté.");
            return;
        }
        var acteRepo = new ActeRepoImpl(connection);
        var ligneRepo = new LigneConsultationRepoImpl(connection, acteRepo);
        var consultationRepo = new ConsultationRepoImpl(connection, ligneRepo);
        var rdvRepo = new RDVRepoImpl(connection);

        var acteService = new ActeServiceImpl(acteRepo);
        var consultationService = new ConsultationServiceImpl(
                consultationRepo, ligneRepo, acteRepo, rdvRepo, connection);

        System.out.println("=== RDV disponibles (tous médecins) ===");
        consultationService.listRdvDisponibles(null).forEach(r ->
                System.out.printf("  RDV #%d %s %s patient=%s statut=%s%n",
                        r.idRdv(), r.date(), r.heure(), r.idPatient(), r.statut()));

        System.out.println("\n=== Création d'un acte de test ===");
        var created = acteService.create(new ActeCreateRequest(
                "TEST_RDV", "Acte test RDV", null, new BigDecimal("50.00"), 10, true));

        System.out.println("\n=== Démarrage SANS RDV ===");
        var started = consultationService.startFromRdv(
                new ConsultationStartRequest(null, 1L, 2L, "Note smoke"));
        System.out.println("  Consultation #" + started.idConsultation());

        consultationService.addLigne(
                started.idConsultation(),
                new LigneConsultationRequest(created.idActe(), 11, null, 1));

        var closed = consultationService.terminer(started.idConsultation());
        System.out.println("  Après clôture: " + closed.statut());

        consultationService.findByStatut(StatutConsultation.TERMINEE).stream().limit(3)
                .forEach(c -> System.out.println("  TERMINE #" + c.idConsultation()));

        System.out.println("\n=== Smoke test OK ===");
        connection.close();
    }
}
