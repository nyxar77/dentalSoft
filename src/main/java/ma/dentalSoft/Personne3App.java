package ma.dentalSoft;

import ma.dentalSoft.config.ApplicationContext;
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
import ma.dentalSoft.ui.views.DocumentsMedicauxPanel;
import ma.dentalSoft.ui.views.OdontogrammePanel;
import ma.dentalSoft.ui.views.StockManagementPanel;

import javax.swing.*;
import java.nio.file.Paths;
import java.sql.Connection;

/**
 * Lanceur de démonstration des 3 modules de la Personne 3 (Stock, Odontogramme, Documents),
 * en attendant leur intégration dans InterfaceAdmin / InterfaceSecretaire / InterfaceMedecin.
 */
public class Personne3App {

    /** TODO : remplacer par l'id de l'utilisateur connecté (session du socle Authentification). */
    private static final long UTILISATEUR_DE_TEST = 1L;

    /** Dossier (relatif au dossier de lancement) où sont copiés les fichiers importés. */
    private static final String DOSSIER_DOCUMENTS = "documents_medicaux";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Connection connection = ApplicationContext.getInstance().getBean(Connection.class);

                if (connection == null) {
                    JOptionPane.showMessageDialog(null,
                            "Impossible de se connecter à la base de données.",
                            "Erreur", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // --- Stock ---
                var fournitureRepo = new FournitureRepoImpl(connection);
                var mouvementRepo = new MouvementStockRepoImpl(connection);
                var stockPanel = new StockManagementPanel();
                new FournitureController(
                        stockPanel,
                        new FournitureServiceImpl(fournitureRepo),
                        new StockServiceImpl(fournitureRepo, mouvementRepo),
                        () -> UTILISATEUR_DE_TEST);

                // --- Odontogramme ---
                var odontogrammePanel = new OdontogrammePanel();
                new OdontogrammeController(
                        odontogrammePanel, new EtatDentServiceImpl(new EtatDentRepoImpl(connection)));

                // --- Documents & radiographies ---
                var documentsPanel = new DocumentsMedicauxPanel();
                new DocumentMedicalController(
                        documentsPanel,
                        new DocumentMedicalServiceImpl(
                                new DocumentMedicalRepoImpl(connection), Paths.get(DOSSIER_DOCUMENTS)));

                JTabbedPane onglets = new JTabbedPane();
                onglets.addTab("Stock", stockPanel);
                onglets.addTab("Odontogramme", odontogrammePanel);
                onglets.addTab("Documents & Radios", documentsPanel);

                JFrame frame = new JFrame("DentalSoft - Personne 3");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(onglets);
                frame.setSize(1100, 750);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);

            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Erreur au lancement : " + e.getMessage(),
                        "Erreur", JOptionPane.ERROR_MESSAGE);
                e.printStackTrace();
            }
        });
    }
}