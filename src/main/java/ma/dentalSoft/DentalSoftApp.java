
package ma.dentalSoft;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.ui.InterfaceSecretaire;
import ma.dentalSoft.ui.controllers.RDVController;

import javax.swing.*;

public class DentalSoftApp {

    public static void main(String[] args) {

        // Initialisation du contexte de l'application
        var ctx = ApplicationContext.getInstance();

        // Récupération du contrôleur RDV
        var rdvController = ctx.getBean(RDVController.class);

        if (rdvController == null) {
            System.err.println(
                    "Impossible d'initialiser RDVController."
            );
            return;
        }

        // Lancement de l'interface graphique
        SwingUtilities.invokeLater(() -> {
            InterfaceSecretaire interfaceSecretaire =
                    new InterfaceSecretaire(rdvController);

            interfaceSecretaire.setVisible(true);
        });
    }
}
