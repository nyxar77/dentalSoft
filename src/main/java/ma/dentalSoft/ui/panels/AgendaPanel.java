
package ma.dentalSoft.ui.panels;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.ui.controllers.RDVController;
import ma.dentalSoft.ui.palette.Theme;
import ma.dentalSoft.ui.views.Personne6Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AgendaPanel extends JPanel {

    private final RDVController controller;
    private final UserPrincipal principal;

    private final JTextField txtDate = new JTextField(12);
    private final JTextField txtMedecin = new JTextField(10);

    private final JComboBox<String> cmbVue =
            new JComboBox<>(new String[]{"Jour", "Semaine"});

    private final JComboBox<String> cmbStatut =
            new JComboBox<>();

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new Object[]{
                            "ID", "Date", "Heure", "Motif",
                            "Statut", "Médecin", "Dossier médical"
                    }, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable table = new JTable(tableModel);

    private final JButton btnActualiser =
            new JButton("Afficher");

    public AgendaPanel(
            RDVController controller,
            UserPrincipal principal
    ) {

        if (controller == null || principal == null) {
            throw new IllegalArgumentException(
                    "Le contrôleur et l'utilisateur connecté sont obligatoires."
            );
        }

        if (principal.role() != Role.MEDECIN
                && principal.role() != Role.SECRETAIRE) {
            throw new IllegalArgumentException(
                    "L'Agenda est accessible uniquement au médecin et au secrétaire."
            );
        }

        this.controller = controller;
        this.principal = principal;

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.background());
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        Personne6Theme.styleField(txtDate);
        Personne6Theme.styleField(txtMedecin);
        Personne6Theme.stylePrimaryButton(btnActualiser);
        Personne6Theme.styleTable(table);

        initialiserStatuts();

        add(createFilterPanel(), BorderLayout.NORTH);
        JScrollPane tableScroll = createTablePanel();
        Personne6Theme.styleScrollPane(tableScroll);
        add(tableScroll, BorderLayout.CENTER);

        btnActualiser.addActionListener(
                e -> actualiserAgenda()
        );

        actualiserAgenda();
    }

    private void initialiserStatuts() {

        cmbStatut.addItem("Tous");

        for (StatutRDV statut : StatutRDV.values()) {
            cmbStatut.addItem(statut.name());
        }
    }

    private JPanel createFilterPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.surface());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(Theme.border()),
                        "Filtres de l'agenda"),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        ajouterChamp(panel, gbc, 0, 0,
                "Date (AAAA-MM-JJ)", txtDate);

        gbc.gridx = 2;
        gbc.gridy = 0;
        gbc.weightx = 0;

        panel.add(new JLabel("Affichage :"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 1;

        panel.add(cmbVue, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;

        panel.add(new JLabel("Statut :"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;

        panel.add(cmbStatut, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;

        if (principal.role() == Role.SECRETAIRE) {

            panel.add(new JLabel("ID Médecin :"), gbc);

            gbc.gridx = 3;
            gbc.weightx = 1;

            panel.add(txtMedecin, gbc);

        } else {

            JLabel lblMedecin = new JLabel(
                    "Mes rendez-vous uniquement"
            );

            gbc.gridx = 2;
            gbc.gridwidth = 2;
            gbc.weightx = 1;

            panel.add(lblMedecin, gbc);

            gbc.gridwidth = 1;
        }

        gbc.gridx = 4;
        gbc.gridy = 0;
        gbc.gridheight = 2;
        gbc.weightx = 0;

        panel.add(btnActualiser, gbc);

        gbc.gridheight = 1;

        txtDate.setText(LocalDate.now().toString());

        return panel;
    }

    private void ajouterChamp(
            JPanel panel,
            GridBagConstraints gbc,
            int x,
            int y,
            String label,
            JTextField field
    ) {

        gbc.gridx = x;
        gbc.gridy = y;
        gbc.weightx = 0;

        panel.add(new JLabel(label + " :"), gbc);

        gbc.gridx = x + 1;
        gbc.weightx = 1;

        panel.add(field, gbc);
    }

    private JScrollPane createTablePanel() {

        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        table.setRowHeight(28);
        table.getTableHeader().setReorderingAllowed(false);

        return new JScrollPane(table);
    }

    public void actualiserAgenda() {

        try {

            LocalDate date = LocalDate.parse(
                    txtDate.getText().trim()
            );

            boolean vueSemaine =
                    "Semaine".equals(cmbVue.getSelectedItem());

            LocalDate dateDebut;
            LocalDate dateFin;

            if (vueSemaine) {

                dateDebut = date.with(
                        DayOfWeek.MONDAY
                );

                dateFin = dateDebut.plusDays(6);

            } else {

                dateDebut = date;
                dateFin = date;
            }

            List<RDV> rendezVous =
                    chargerRendezVous(dateDebut, dateFin);

            appliquerFiltres(rendezVous);

            rendezVous.sort(
                    Comparator.comparing(RDV::getDate)
                            .thenComparing(RDV::getHeure)
            );

            afficherRendezVous(rendezVous);

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Impossible de charger l'agenda.\n"
                            + "Vérifiez la date saisie (AAAA-MM-JJ).\n"
                            + e.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private List<RDV> chargerRendezVous(
            LocalDate dateDebut,
            LocalDate dateFin
    ) {

        List<RDV> rendezVous;

        if (principal.role() == Role.MEDECIN) {

            rendezVous = controller.findByMedecin(
                    principal.id()
            );

        } else {

            String idMedecinTexte =
                    txtMedecin.getText().trim();

            if (!idMedecinTexte.isEmpty()) {

                Long idMedecin =
                        Long.parseLong(idMedecinTexte);

                if (idMedecin <= 0) {
                    throw new IllegalArgumentException(
                            "L'identifiant du médecin doit être positif."
                    );
                }

                rendezVous = controller.findByMedecin(
                        idMedecin
                );

            } else {

                rendezVous = controller.findByPeriod(
                        dateDebut,
                        dateFin
                );
            }
        }

        return rendezVous == null
                ? new ArrayList<>()
                : new ArrayList<>(rendezVous);
    }

    private void appliquerFiltres(List<RDV> rendezVous) {

        LocalDate date = LocalDate.parse(
                txtDate.getText().trim()
        );

        boolean vueSemaine =
                "Semaine".equals(cmbVue.getSelectedItem());

        LocalDate dateDebut = vueSemaine
                ? date.with(DayOfWeek.MONDAY)
                : date;

        LocalDate dateFin = vueSemaine
                ? dateDebut.plusDays(6)
                : date;

        String statutSelectionne =
                (String) cmbStatut.getSelectedItem();

        rendezVous.removeIf(rdv -> {

            boolean horsPeriode =
                    rdv.getDate().isBefore(dateDebut)
                            || rdv.getDate().isAfter(dateFin);

            boolean mauvaisStatut =
                    statutSelectionne != null
                            && !"Tous".equals(statutSelectionne)
                            && !statutSelectionne.equals(
                            rdv.getStatut().name()
                    );

            return horsPeriode || mauvaisStatut;
        });
    }

    private void afficherRendezVous(List<RDV> rendezVous) {

        tableModel.setRowCount(0);

        for (RDV rdv : rendezVous) {

            tableModel.addRow(new Object[]{
                    rdv.getIdRdv(),
                    rdv.getDate(),
                    rdv.getHeure(),
                    rdv.getMotif(),
                    rdv.getStatut(),
                    rdv.getIdMedecin(),
                    rdv.getIdDm()
            });
        }
    }
}
