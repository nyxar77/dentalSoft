package ma.dentalSoft;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.repository.api.FournitureRepo;
import ma.dentalSoft.repository.api.MouvementStockRepo;
import ma.dentalSoft.repository.jdbcMySql.FournitureRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.MouvementStockRepoImpl;
import ma.dentalSoft.service.api.FournitureService;
import ma.dentalSoft.service.api.StockService;
import ma.dentalSoft.service.impl.FournitureServiceImpl;
import ma.dentalSoft.service.impl.StockServiceImpl;
import ma.dentalSoft.ui.controllers.FournitureController;
import ma.dentalSoft.ui.views.StockManagementPanel;

import javax.swing.*;
import java.sql.Connection;

/**
 * Lanceur de test du module Stock (en attendant l'intégration dans InterfaceAdmin / InterfaceSecretaire).
 */
public class StockApp {

    /** TODO : remplacer par l'id de l'utilisateur connecté (session du socle Authentification). */
    private static final long UTILISATEUR_DE_TEST = 1L;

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

                FournitureRepo fournitureRepo = new FournitureRepoImpl(connection);
                MouvementStockRepo mouvementRepo = new MouvementStockRepoImpl(connection);
                FournitureService fournitureService = new FournitureServiceImpl(fournitureRepo);
                StockService stockService = new StockServiceImpl(fournitureRepo, mouvementRepo);

                StockManagementPanel panel = new StockManagementPanel();
                new FournitureController(panel, fournitureService, stockService, () -> UTILISATEUR_DE_TEST);

                JFrame frame = new JFrame("DentalSoft - Gestion du stock");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(panel);
                frame.setSize(950, 700);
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