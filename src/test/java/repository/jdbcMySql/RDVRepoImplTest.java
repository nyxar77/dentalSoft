
package ma.dentalSoft.repository.jdbcMySql;

import ma.dentalSoft.config.JdbcConnectionFactory;
import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class RDVRepoImplTest {

    private Connection connection;
    private RDVRepoImpl repository;

    private final Long idMedecin = 2L;
    private final Long idSecretaire = 3L;
    private Long idDossier; private int rdvMedecinAvant; private int rdvAnnulesAvant;

    private final LocalDate date1 = LocalDate.of(2030, 1, 10);
    private final LocalDate date2 = LocalDate.of(2030, 1, 11);

    @BeforeEach
    void setUp() throws Exception {

        Properties properties = loadProperties();

        connection = JdbcConnectionFactory.createConnection(properties);

        assertNotNull(connection,
                "Impossible de se connecter à la base DentalSoft");

        connection.setAutoCommit(false);

        repository = new RDVRepoImpl(connection);

        long idPatient;
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO patients (nom_p, prenom_p, age) VALUES ('Test', 'RDV', 30)",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                assertTrue(keys.next());
                idPatient = keys.getLong(1);
            }
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO dossier_medical (date_creation, id_patient, id_medecin_traitant) VALUES (?, ?, ?)",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setDate(1, Date.valueOf(date1));
            statement.setLong(2, idPatient);
            statement.setLong(3, idMedecin);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                assertTrue(keys.next());
                idDossier = keys.getLong(1);
            }
        }

        rdvMedecinAvant = repository.findByMedecin(idMedecin).size();
        rdvAnnulesAvant = repository.findByStatut(StatutRDV.ANNULE).size();

        // Trois rendez-vous temporaires
        insererRdv(date1, LocalTime.of(9, 0),
                StatutRDV.PLANIFIE);

        insererRdv(date1, LocalTime.of(11, 0),
                StatutRDV.CONFIRME);

        insererRdv(date2, LocalTime.of(10, 0),
                StatutRDV.ANNULE);
    }

    private Properties loadProperties() throws Exception {

        Properties properties = new Properties();

        String configuredPath =
                System.getProperty("dentalsoft.config");

        if (configuredPath != null && !configuredPath.isBlank()) {

            Path path = Path.of(configuredPath);

            try (InputStream input = Files.newInputStream(path)) {
                properties.load(input);
            }

            return properties;
        }

        Path externalFile = Path.of("application.properties");

        if (Files.isRegularFile(externalFile)) {

            try (InputStream input =
                         Files.newInputStream(externalFile)) {
                properties.load(input);
            }

            return properties;
        }

        try (InputStream input = getClass()
                .getClassLoader()
                .getResourceAsStream("application.properties")) {

            assertNotNull(input,
                    "application.properties introuvable");

            properties.load(input);
        }

        return properties;
    }

    private Long trouverPatientDisponible() throws Exception {

        String sql =
                "SELECT p.id_p "
                        + "FROM patients p "
                        + "LEFT JOIN dossier_medical dm "
                        + "ON p.id_p = dm.id_patient "
                        + "WHERE dm.id_dm IS NULL "
                        + "ORDER BY p.id_p LIMIT 1";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getLong("id_p");
            }

            return null;
        }
    }

    private void insererRdv(
            LocalDate date,
            LocalTime heure,
            StatutRDV statut
    ) throws Exception {

        String sql =
                "INSERT INTO rdv "
                        + "(date, heure, motif, statut, "
                        + "id_secretaire, id_medecin, id_dm) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(date));
            statement.setTime(2, Time.valueOf(heure));
            statement.setString(3, "Rendez-vous de test");
            statement.setString(4, statut.name());
            statement.setLong(5, idSecretaire);
            statement.setLong(6, idMedecin);
            statement.setLong(7, idDossier);

            statement.executeUpdate();
        }
    }

    @Test
    void testFindByDate() {

        List<RDV> result = repository.findByDate(date1);

        assertEquals(2, result.size());

        assertEquals(
                LocalTime.of(9, 0),
                result.get(0).getHeure());

        assertEquals(
                LocalTime.of(11, 0),
                result.get(1).getHeure());
    }

    @Test
    void testFindByPeriod() {

        List<RDV> result =
                repository.findByPeriod(date1, date2);

        assertEquals(3, result.size());

        assertTrue(
                result.get(0).getDate()
                        .isBefore(result.get(2).getDate())
                        || result.get(0).getDate()
                        .isEqual(result.get(2).getDate()));
    }

    @Test
    void testFindByMedecin() {

        List<RDV> result =
                repository.findByMedecin(idMedecin);

        assertEquals(rdvMedecinAvant + 3, result.size());

        assertTrue(result.stream()
                .allMatch(rdv ->
                        rdv.getIdMedecin().equals(idMedecin)));
    }

    @Test
    void testFindByStatut() {

        List<RDV> result =
                repository.findByStatut(StatutRDV.ANNULE);

        assertEquals(rdvAnnulesAvant + 1, result.size());

        assertEquals(
                StatutRDV.ANNULE,
                result.get(0).getStatut());
    }

    @Test
    void testFindByDateAvecDateSansRdv() {

        List<RDV> result =
                repository.findByDate(
                        LocalDate.of(2040, 1, 1));

        assertTrue(result.isEmpty());
    }

    @Test
    void testFindByDateAvecDateNull() {

        assertTrue(repository.findByDate(null).isEmpty());
    }

    @Test
    void testFindByPeriodAvecParametresInvalides() {

        assertTrue(
                repository.findByPeriod(null, date2).isEmpty());

        assertTrue(
                repository.findByPeriod(date2, date1).isEmpty());
    }

    @Test
    void testFindByMedecinAvecIdNull() {

        assertTrue(repository.findByMedecin(null).isEmpty());
    }

    @Test
    void testFindByStatutAvecStatutNull() {

        assertTrue(repository.findByStatut(null).isEmpty());
    }

    @AfterEach
    void tearDown() throws Exception {

        if (connection != null && !connection.isClosed()) {

            try {
                connection.rollback();
                System.out.println(
                        "[TEST] Transaction annulée avec succès.");
            } finally {
                connection.close();
            }
        }
    }
}
