package ma.dentalSoft;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.panels.ActeCatalogPanel;
import ma.dentalSoft.ui.panels.ConsultationPanel;

public class ConsultationApp {

    public static void main(String[] args) {
        var ctx = ApplicationContext.getInstance();
        var consultationController = ctx.getBean(ConsultationController.class);
        var acteController = ctx.getBean(ActeController.class);

        if (consultationController == null || acteController == null) {
            System.err.println("Impossible d'initialiser les controllers (vérifie application.properties et MySQL).");
            return;
        }

        SwingUtilities.invokeLater(() -> {
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Consultations", new ConsultationPanel(consultationController, acteController));
            tabs.addTab("Catalogue des actes", new ActeCatalogPanel(acteController));

            JFrame frame = new JFrame("DentalSoft - Consultations");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(tabs);
            frame.setSize(1100, 700);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}