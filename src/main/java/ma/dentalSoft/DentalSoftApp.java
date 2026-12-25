
package ma.dentalSoft;

import java.awt.GraphicsEnvironment;
import javax.swing.SwingUtilities;
import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.ui.InterfaceSecretaire;
import ma.dentalSoft.ui.controllers.RDVController;

import javax.swing.*;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.shared.consoleLog.ConsoleLogger;
import ma.dentalSoft.ui.controllers.LoginController;
import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.palette.alert.Alert;

/**
 * Point d'entrée principal de DentalSoft.
 * Lance l'interface Swing d'authentification sur poste de travail, ou exécute
 * une vérification non bloquante en environnement headless / CI.
 */
public class DentalSoftApp {

    public static void main(String[] args) {
        boolean cliOrCi = isCiOrHeadless(args);
        if (cliOrCi) {
            runHeadlessVerification();
            return;
        }

        SwingUtilities.invokeLater(() -> {
            var context = ApplicationContext.getInstance();
            if (!context.isReady()) {
                Alert.error(
                        null,
                        "DentalSoft ne peut pas démarrer.\n\n"
                                + context.getInitializationError()
                                + "\n\nCorrigez application.properties, puis relancez l'application.");
                return;
            }
            context.getBean(LoginController.class).showLoginView();
        });
    }

    private static boolean isCiOrHeadless(String[] args) {
        if ("true".equalsIgnoreCase(System.getenv("DENTALSOFT_CI")) || GraphicsEnvironment.isHeadless()) {
            return true;
        }
        if (args != null) {
            for (String arg : args) {
                if ("--cli".equalsIgnoreCase(arg)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void runHeadlessVerification() {
        var ctx = ApplicationContext.getInstance();
        if (!ctx.isReady()) {
            ConsoleLogger.error("DentalSoft non initialisé : " + ctx.getInitializationError());
            return;
        }

        var controller = ctx.getBean(PatientController.class);
        if (controller == null) {
            ConsoleLogger.error("Impossible d'initialiser PatientController.");
            return;
        }

        try {
            controller.getAllPatients();
            ConsoleLogger.info("DentalSoft vérifié avec succès.");
        } catch (RepositoryException e) {
            ConsoleLogger.error(e.getSummary());
        }
    }
}
