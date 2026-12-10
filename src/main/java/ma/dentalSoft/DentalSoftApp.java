
package ma.dentalSoft;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.ui.InterfaceSecretaire;
import ma.dentalSoft.ui.controllers.RDVController;

import javax.swing.*;

public class DentalSoftApp {

    public static void main(String[] args) {

        var ctx = ApplicationContext.getInstance();

        var rdvController = ctx.getBean(RDVController.class);

        if (rdvController == null) {
            System.err.println(
                    "Impossible d'initialiser RDVController."
            );
            return;
        }


        SwingUtilities.invokeLater(() -> {
            InterfaceSecretaire interfaceSecretaire =
                    new InterfaceSecretaire(rdvController);

            interfaceSecretaire.setVisible(true);
        });
    }
}
