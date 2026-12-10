package ma.dentalSoft;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Properties;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.config.JdbcConnectionFactory;
import ma.dentalSoft.repository.jdbcMySql.ActeRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.ConsultationRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.LigneConsultationRepoImpl;
import ma.dentalSoft.service.impl.ActeServiceImpl;
import ma.dentalSoft.service.impl.ConsultationServiceImpl;

/**
 * Test manuel de base des repositories et services du module Consultation (semaine 1).
 * Prérequis : MySQL démarré, schema.sql exécuté, application.properties correct.
 *
 * Lancer avec :
 *   mvn -q exec:java -Dexec.mainClass="ma.dentalSoft.ConsultationModuleSmokeTest" \
 *       -Dexec.classpathScope=test
 */
public class ConsultationModuleSmokeTest {

    public static void main(String[] args) throws Exception {
        Properties props = new Properties();
        try (var in = ConsultationModuleSmokeTest.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                System.err.println("application.properties introuvable sur le classpath");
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

        var acteService = new ActeServiceImpl(acteRepo);
        var consultationService = new ConsultationServiceImpl(consultationRepo, ligneRepo, acteRepo);

        System.out.println("=== Catalogue des actes (findAll) ===");
        acteService.findAll().forEach(a ->
                System.out.printf("  [%d] %s — %s (%.2f MAD) actif=%s%n",
                        a.idActe(), a.code(), a.libelle(), a.prixDeBase(), a.actif()));

        System.out.println("\n=== Création d'un acte de test ===");
        var created = acteService.create(new ActeCreateRequest(
                "TEST_ACTE", "Acte de test semaine 1", "Description temporaire",
                new BigDecimal("99.50"), 15, true));
        System.out.println("  Créé : " + created);

        System.out.println("\n=== Démarrage d'une consultation (patient 1, médecin 2) ===");
        var started = consultationService.startFromRdv(
                new ConsultationStartRequest(null, 1L, 2L, "Note initiale semaine 1"));
        System.out.println("  Consultation : " + started.idConsultation()
                + " statut=" + started.statut());

        System.out.println("\n=== Ajout d'une ligne (détartrage) ===");
        var withLigne = consultationService.addLigne(
                started.idConsultation(),
                new LigneConsultationRequest(3L, null, null, 1));
        System.out.println("  Montant total : " + withLigne.montantTotal());
        withLigne.lignes().forEach(l ->
                System.out.printf("    - %s (dent=%s) x%d = %.2f%n",
                        l.libelleActe(), l.numDent(), l.quantite(), l.montantLigne()));

        System.out.println("\n=== Consultations EN_COURS ===");
        consultationService.findByStatut(StatutConsultation.EN_COURS)
                .forEach(c -> System.out.printf("  #%d patient=%d medecin=%d lignes=%d%n",
                        c.idConsultation(), c.idPatient(), c.idMedecin(), c.nombreLignes()));

        // Nettoyage de l'acte de test
        acteService.deleteById(created.idActe());
        System.out.println("\n=== Smoke test terminé avec succès ===");
        connection.close();
    }
}
