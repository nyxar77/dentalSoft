
package ma.dentalSoft;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.domain.Medicament;
import ma.dentalSoft.repository.api.MedicamentRepo;
import ma.dentalSoft.repository.jdbcMySql.MedicamentRepoImpl;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.impl.MedicamentServiceImpl;
import ma.dentalSoft.ui.controllers.MedicamentController;
import ma.dentalSoft.ui.views.MedicamentCatalogPanel;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MedicamentApp {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            try {
                ApplicationContext context = ApplicationContext.getInstance();
                Connection connection = context.getBean(Connection.class);

                MedicamentService service;

                if (connection != null) {
                    service = context.getBean(MedicamentService.class);

                    if (service == null) {
                        MedicamentRepo repo = new MedicamentRepoImpl(connection);
                        service = new MedicamentServiceImpl(repo);
                    }
                } else {
                    System.out.println(
                            "[UI] Mode démo en mémoire activé (MySQL non connecté)."
                    );
                    service = new MedicamentServiceImpl(
                            new InMemoryMedicamentRepo()
                    );
                }

                JFrame frame = new JFrame("Gestion des médicaments");
                MedicamentCatalogPanel view = new MedicamentCatalogPanel();

                new MedicamentController(view, service);

                frame.setContentPane(view);
                frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
                frame.setSize(1100, 700);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);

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

    private static final class InMemoryMedicamentRepo
            implements MedicamentRepo {

        private final Map<Integer, Medicament> store =
                new LinkedHashMap<>();

        private int nextId = 1;

        private InMemoryMedicamentRepo() {
            save(new Medicament(null, "Amoxicilline 1g",
                    "Laprophan", new BigDecimal("45.00")));

            save(new Medicament(null, "Paracétamol 1000",
                    "Sothema", new BigDecimal("15.50")));

            save(new Medicament(null, "Ibuprofène 400mg",
                    "Cooper", new BigDecimal("28.00")));
        }

        @Override
        public List<Medicament> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Medicament findById(Integer identity) {
            return store.get(identity);
        }

        @Override
        public Medicament save(Medicament newElement) {
            int id = nextId++;
            newElement.setId(id);
            store.put(id, newElement);
            return newElement;
        }

        @Override
        public boolean update(Medicament newValuesElement) {
            if (newValuesElement == null
                    || !store.containsKey(newValuesElement.getId())) {
                return false;
            }

            store.put(newValuesElement.getId(), newValuesElement);
            return true;
        }

        @Override
        public boolean delete(Medicament element) {
            return element != null && deleteById(element.getId());
        }

        @Override
        public boolean deleteById(Integer identity) {
            return store.remove(identity) != null;
        }

        @Override
        public List<Medicament> findByNomLike(String mc) {
            String filter = (mc == null ? "" : mc.trim())
                    .toLowerCase(Locale.ROOT);

            return store.values().stream()
                    .filter(m -> m.getNom() != null
                            && m.getNom().toLowerCase(Locale.ROOT)
                            .contains(filter))
                    .toList();
        }
    }
}
