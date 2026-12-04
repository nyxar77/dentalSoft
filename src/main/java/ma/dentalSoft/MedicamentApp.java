
package ma.dentalSoft;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.repository.api.MedicamentRepo;
import ma.dentalSoft.repository.jdbcMySql.MedicamentRepoImpl;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.impl.MedicamentServiceImpl;
import ma.dentalSoft.ui.controllers.MedicamentController;
import ma.dentalSoft.ui.views.MedicamentView;

import javax.swing.*;
import java.sql.Connection;

public class MedicamentApp {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            try {
                ApplicationContext context = ApplicationContext.getInstance();

                Connection connection = context.getBean(Connection.class);

                if (connection == null) {
                    JOptionPane.showMessageDialog(
                            null,
                            "Impossible de se connecter à la base de données.",
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE
                    );
                    return;
                }

                MedicamentRepo repo = new MedicamentRepoImpl(connection);
                MedicamentService service = new MedicamentServiceImpl(repo);

                MedicamentView view = new MedicamentView();
                new MedicamentController(view, service);

                view.setVisible(true);

            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                        null,
                        "Erreur au lancement : " + e.getMessage(),
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
                e.printStackTrace();
            }
        });
    }
}
