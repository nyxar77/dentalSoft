package ma.dentalSoft.ui.views;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.repository.jdbc.JdbcUtil;
import ma.dentalSoft.repository.jdbcMySql.DocumentMedicalRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.EtatDentRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.FournitureRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.MouvementStockRepoImpl;
import ma.dentalSoft.service.impl.DocumentMedicalServiceImpl;
import ma.dentalSoft.service.impl.EtatDentServiceImpl;
import ma.dentalSoft.service.impl.FournitureServiceImpl;
import ma.dentalSoft.service.impl.StockServiceImpl;
import ma.dentalSoft.ui.controllers.DocumentMedicalController;
import ma.dentalSoft.ui.controllers.FournitureController;
import ma.dentalSoft.ui.controllers.OdontogrammeController;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Construit les écrans de la Personne 3, prêts à être ajoutés dans la fenêtre principale. */
public final class Personne3Modules {

    private record Dossier(Long idDm, String patient) {
        @Override
        public String toString() {
            return patient + " (dossier n°" + idDm + ")";
        }
    }

    private Personne3Modules() {
    }

    public static JPanel stock(Long idUtilisateur) {
        Connection connection = connexion();
        var fournitureRepo = new FournitureRepoImpl(connection);
        var panel = new StockManagementPanel();
        new FournitureController(
                panel,
                new FournitureServiceImpl(fournitureRepo),
                new StockServiceImpl(fournitureRepo, new MouvementStockRepoImpl(connection)),
                () -> idUtilisateur);
        return panel;
    }

    public static JPanel odontogramme() {
        var panel = new OdontogrammePanel();
        var controller = new OdontogrammeController(
                panel, new EtatDentServiceImpl(new EtatDentRepoImpl(connexion())));
        return avecChoixPatient(panel, controller::chargerDossier);
    }

    public static JPanel documents() {
        var panel = new DocumentsMedicauxPanel();
        var controller = new DocumentMedicalController(
                panel,
                new DocumentMedicalServiceImpl(
                        new DocumentMedicalRepoImpl(connexion()), Paths.get("documents_medicaux")));
        return avecChoixPatient(panel, controller::chargerDossier);
    }

    private static Connection connexion() {
        return ApplicationContext.getInstance().getBean(Connection.class);
    }

    private static JPanel avecChoixPatient(JPanel contenu, Consumer<Long> charger) {
        var choix = new JComboBox<Dossier>();
        var actualiser = new JButton("Actualiser");
        Runnable remplir = () -> {
            try {
                choix.removeAllItems();
                lireDossiers().forEach(choix::addItem);
                choix.setSelectedIndex(-1);
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(contenu, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        };
        remplir.run();
        choix.addActionListener(e -> {
            if (choix.getSelectedItem() instanceof Dossier dossier) {
                charger.accept(dossier.idDm());
            }
        });
        actualiser.addActionListener(e -> remplir.run());

        var barre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barre.add(new JLabel("Patient :"));
        barre.add(choix);
        barre.add(actualiser);

        var page = new JPanel(new BorderLayout());
        page.add(barre, BorderLayout.NORTH);
        page.add(contenu, BorderLayout.CENTER);
        return page;
    }

    private static List<Dossier> lireDossiers() {
        var sql = "SELECT d.id_dm, p.nom_p, p.prenom_p FROM dossier_medical d "
                + "JOIN patients p ON p.id_p = d.id_patient ORDER BY p.nom_p, p.prenom_p";
        var dossiers = new ArrayList<Dossier>();
        PreparedStatement statement = null;
        ResultSet rs = null;
        try {
            statement = JdbcUtil.prepareStatement(connexion(), sql, false);
            rs = statement.executeQuery();
            while (rs.next()) {
                dossiers.add(new Dossier(rs.getLong("id_dm"),
                        rs.getString("nom_p") + " " + rs.getString("prenom_p")));
            }
            return dossiers;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des dossiers médicaux", e);
        } finally {
            JdbcUtil.closeResource(rs);
            JdbcUtil.closeResource(statement);
        }
    }
}
