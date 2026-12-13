package ma.dentalSoft;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.repository.api.FournitureRepo;
import ma.dentalSoft.repository.jdbcMySql.FournitureRepoImpl;
import ma.dentalSoft.service.api.FournitureService;
import ma.dentalSoft.service.impl.FournitureServiceImpl;
import ma.dentalSoft.ui.controllers.FournitureController;
import ma.dentalSoft.ui.views.StockManagementPanel;

import javax.swing.*;
import java.sql.Connection;

public class StockApp {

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

                FournitureRepo repo = new FournitureRepoImpl(connection);
                FournitureService service = new FournitureServiceImpl(repo);

                StockManagementPanel panel = new StockManagementPanel();
                new FournitureController(panel, service);

                JFrame frame = new JFrame("DentalSoft - Gestion du stock");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(panel);
                frame.setSize(900, 600);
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