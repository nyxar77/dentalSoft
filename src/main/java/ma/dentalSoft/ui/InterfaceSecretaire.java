
package ma.dentalSoft.ui;

import ma.dentalSoft.ui.controllers.RDVController;
import ma.dentalSoft.ui.panels.RdvBookingPanel;

import javax.swing.*;
import java.awt.*;

public class InterfaceSecretaire extends JFrame {

    private final RDVController rdvController;

    public InterfaceSecretaire(RDVController rdvController) {
        this.rdvController = rdvController;

        initialiserInterface();
    }

    private void initialiserInterface() {
        setTitle("DentalSoft - Espace Secrétaire");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // En-tête
        JLabel titre = new JLabel(
                "Gestion des rendez-vous",
                SwingConstants.CENTER
        );

        titre.setFont(new Font("Arial", Font.BOLD, 24));
        titre.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));

        add(titre, BorderLayout.NORTH);

        // Formulaire de gestion des rendez-vous
        RdvBookingPanel rdvPanel = new RdvBookingPanel(rdvController);
        add(rdvPanel, BorderLayout.CENTER);
    }
}
