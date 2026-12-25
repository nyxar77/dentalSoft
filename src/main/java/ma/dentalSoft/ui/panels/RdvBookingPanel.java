
package ma.dentalSoft.ui.panels;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.ui.controllers.DisponibiliteController;
import ma.dentalSoft.ui.controllers.RDVController;
import ma.dentalSoft.ui.palette.Theme;
import ma.dentalSoft.ui.views.Personne6Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class RdvBookingPanel extends JPanel {

    private final RDVController controller;
    private final DisponibiliteController disponibiliteController;

    private final JTextField txtDate = new JTextField(12);
    private final JTextField txtHeure = new JTextField(12);
    private final JTextField txtMotif = new JTextField(20);
    private final JTextField txtSecretaire = new JTextField(12);
    private final JTextField txtMedecin = new JTextField(12);
    private final JTextField txtDossier = new JTextField(12);

    private final JLabel lblDisponibilite =
            new JLabel("Disponibilité non vérifiée.");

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

    private final JButton btnAjouter = new JButton("Ajouter");
    private final JButton btnModifier = new JButton("Modifier");
    private final JButton btnConfirmer = new JButton("Confirmer");
    private final JButton btnAnnuler = new JButton("Annuler");
    private final JButton btnActualiser = new JButton("Actualiser");
    private final JButton btnVider = new JButton("Vider");
    private final JButton btnVerifierDisponibilite =
            new JButton("Vérifier disponibilité");

    public RdvBookingPanel(RDVController controller) {

        if (controller == null) {
            throw new IllegalArgumentException(
                    "Le contrôleur RDV ne peut pas être null."
            );
        }

        this.controller = controller;

        this.disponibiliteController =
                ApplicationContext.getInstance()
                        .getBean(DisponibiliteController.class);

        if (this.disponibiliteController == null) {
            throw new IllegalStateException(
                    "Le contrôleur de disponibilité n'est pas initialisé."
            );
        }

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.background());
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        Personne6Theme.styleField(txtDate);
        Personne6Theme.styleField(txtHeure);
        Personne6Theme.styleField(txtMotif);
        Personne6Theme.styleField(txtSecretaire);
        Personne6Theme.styleField(txtMedecin);
        Personne6Theme.styleField(txtDossier);
        Personne6Theme.styleSecondaryButton(btnVerifierDisponibilite);
        Personne6Theme.styleAccentButton(btnAjouter);
        Personne6Theme.stylePrimaryButton(btnModifier);
        Personne6Theme.styleAccentButton(btnConfirmer);
        Personne6Theme.styleDangerButton(btnAnnuler);
        Personne6Theme.styleSecondaryButton(btnActualiser);
        Personne6Theme.styleSecondaryButton(btnVider);

        lblDisponibilite.setFont(Theme.font(Font.BOLD, 13));
        lblDisponibilite.setForeground(Theme.textMuted());

        add(createFormPanel(), BorderLayout.NORTH);
        JScrollPane tableScroll = createTablePanel();
        Personne6Theme.styleScrollPane(tableScroll);
        add(tableScroll, BorderLayout.CENTER);
        add(createButtonPanel(), BorderLayout.SOUTH);

        configureEvents();
        actualiserTableau();
    }



    private JPanel createFormPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.surface());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(Theme.border()),
                        "Informations du rendez-vous"),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        ajouterChamp(panel, gbc, 0, 0,
                "Date (AAAA-MM-JJ)", txtDate);

        ajouterChamp(panel, gbc, 2, 0,
                "Heure (HH:MM)", txtHeure);

        ajouterChamp(panel, gbc, 0, 1,
                "Motif", txtMotif);

        ajouterChamp(panel, gbc, 0, 2,
                "ID Secrétaire", txtSecretaire);

        ajouterChamp(panel, gbc, 2, 2,
                "ID Médecin", txtMedecin);

        ajouterChamp(panel, gbc, 0, 3,
                "ID Dossier médical", txtDossier);

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0;

        panel.add(btnVerifierDisponibilite, gbc);

        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.gridwidth = 3;
        gbc.weightx = 1;

        panel.add(lblDisponibilite, gbc);

        gbc.gridwidth = 1;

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

        Personne6Theme.styleTable(table);
        table.getTableHeader().setReorderingAllowed(false);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                remplirFormulaireDepuisTableau();
            }
        });

        return new JScrollPane(table);
    }



    private JPanel createButtonPanel() {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        panel.setOpaque(false);

        panel.add(btnAjouter);
        panel.add(btnModifier);
        panel.add(btnConfirmer);
        panel.add(btnAnnuler);
        panel.add(btnActualiser);
        panel.add(btnVider);

        return panel;
    }



    private void configureEvents() {

        btnAjouter.addActionListener(e -> ajouterRendezVous());

        btnModifier.addActionListener(e -> modifierRendezVous());

        btnConfirmer.addActionListener(e -> changerStatut(true));

        btnAnnuler.addActionListener(e -> changerStatut(false));

        btnActualiser.addActionListener(e -> actualiserTableau());

        btnVider.addActionListener(e -> viderFormulaire());

        btnVerifierDisponibilite.addActionListener(
                e -> verifierDisponibilite()
        );
    }



    private void verifierDisponibilite() {

        try {
            String dateTexte = txtDate.getText().trim();
            String heureTexte = txtHeure.getText().trim();
            String medecinTexte = txtMedecin.getText().trim();

            if (dateTexte.isEmpty()
                    || heureTexte.isEmpty()
                    || medecinTexte.isEmpty()) {

                throw new IllegalArgumentException(
                        "Veuillez saisir la date, l'heure et l'identifiant du médecin."
                );
            }

            LocalDate date = LocalDate.parse(dateTexte);
            LocalTime heure = LocalTime.parse(heureTexte);
            Long idMedecin = Long.parseLong(medecinTexte);

            boolean disponible =
                    disponibiliteController.verifierDisponibilite(
                            idMedecin,
                            date,
                            heure
                    );

            if (disponible) {
                lblDisponibilite.setText("Créneau disponible.");
                lblDisponibilite.setForeground(new Color(0, 128, 0));
            } else {
                lblDisponibilite.setText(
                        "Ce médecin a déjà un rendez-vous sur ce créneau."
                );
                lblDisponibilite.setForeground(Color.RED);
            }

        } catch (Exception e) {
            lblDisponibilite.setText("Vérification impossible.");
            lblDisponibilite.setForeground(Color.RED);
            afficherErreur(e);
        }
    }



    private void ajouterRendezVous() {

        try {
            RDV rdv = construireRendezVous();

            RDV resultat = controller.save(rdv);

            if (resultat != null) {
                afficherMessage(
                        "Rendez-vous ajouté avec succès."
                );

                actualiserTableau();
                viderFormulaire();
            }

        } catch (Exception e) {
            afficherErreur(e);
        }
    }



    private void modifierRendezVous() {

        Long idRdv = getSelectedRdvId();

        if (idRdv == null) {
            afficherMessage(
                    "Veuillez sélectionner un rendez-vous."
            );
            return;
        }

        try {
            RDV rdv = construireRendezVous();
            rdv.setIdRdv(idRdv);

            boolean resultat = controller.update(rdv);

            if (resultat) {
                afficherMessage(
                        "Rendez-vous modifié avec succès."
                );

                actualiserTableau();
                viderFormulaire();

            } else {
                afficherMessage(
                        "Aucun rendez-vous n'a été modifié."
                );
            }

        } catch (Exception e) {
            afficherErreur(e);
        }
    }


    private void changerStatut(boolean confirmer) {

        Long idRdv = getSelectedRdvId();

        if (idRdv == null) {
            afficherMessage(
                    "Veuillez sélectionner un rendez-vous."
            );
            return;
        }

        int choix = JOptionPane.showConfirmDialog(
                this,
                confirmer
                        ? "Confirmer ce rendez-vous ?"
                        : "Annuler ce rendez-vous ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION
        );

        if (choix != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean resultat = confirmer
                    ? controller.confirmer(idRdv)
                    : controller.annuler(idRdv);

            if (resultat) {
                afficherMessage(
                        confirmer
                                ? "Rendez-vous confirmé."
                                : "Rendez-vous annulé."
                );

                actualiserTableau();
                viderFormulaire();

            } else {
                afficherMessage(
                        "L'opération n'a pas pu être effectuée."
                );
            }

        } catch (Exception e) {
            afficherErreur(e);
        }
    }

    private void afficherMessage(String s) {
    }


    private RDV construireRendezVous() {

        String date = txtDate.getText().trim();
        String heure = txtHeure.getText().trim();

        if (date.isEmpty() || heure.isEmpty()) {
            throw new IllegalArgumentException(
                    "La date et l'heure sont obligatoires."
            );
        }

        return RDV.builder()
                .date(LocalDate.parse(date))
                .heure(LocalTime.parse(heure))
                .motif(txtMotif.getText().trim())
                .statut(StatutRDV.PLANIFIE)
                .idSecretaire(Long.parseLong(
                        txtSecretaire.getText().trim()
                ))
                .idMedecin(Long.parseLong(
                        txtMedecin.getText().trim()
                ))
                .idDm(Long.parseLong(
                        txtDossier.getText().trim()
                ))
                .build();
    }



    public void actualiserTableau() {

        try {
            tableModel.setRowCount(0);

            List<RDV> rendezVous = controller.getAllRDV();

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

        } catch (Exception e) {
            afficherErreur(e);
        }
    }



    private void remplirFormulaireDepuisTableau() {

        int ligne = table.getSelectedRow();

        if (ligne < 0) {
            return;
        }

        try {
            Long idRdv = Long.parseLong(
                    tableModel.getValueAt(ligne, 0).toString()
            );

            RDV rdv = controller.findById(idRdv);

            if (rdv == null) {
                return;
            }

            txtDate.setText(rdv.getDate().toString());
            txtHeure.setText(rdv.getHeure().toString());

            txtMotif.setText(
                    rdv.getMotif() == null ? "" : rdv.getMotif()
            );

            txtMedecin.setText(rdv.getIdMedecin().toString());
            txtDossier.setText(rdv.getIdDm().toString());
            txtSecretaire.setText(rdv.getIdSecretaire().toString());

            lblDisponibilite.setText("Disponibilité non vérifiée.");
            lblDisponibilite.setForeground(Color.BLACK);

        } catch (Exception e) {
            afficherErreur(e);
        }
    }



    private Long getSelectedRdvId() {

        int ligne = table.getSelectedRow();

        if (ligne < 0) {
            return null;
        }

        return Long.parseLong(
                tableModel.getValueAt(ligne, 0).toString()
        );
    }



    private void viderFormulaire() {

        txtDate.setText("");
        txtHeure.setText("");
        txtMotif.setText("");
        txtSecretaire.setText("");
        txtMedecin.setText("");
        txtDossier.setText("");

        lblDisponibilite.setText("Disponibilité non vérifiée.");
        lblDisponibilite.setForeground(Color.BLACK);

        table.clearSelection();
    }



    private void afficherErreur(Exception e) {

        String message = e.getMessage();

        if (message == null) {
            message = "Une erreur est survenue.";
        }

        if (message.toLowerCase().contains("indisponible")
                || message.toLowerCase().contains("conflit")) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ce médecin a déjà un rendez-vous sur ce créneau.\n"
                            + "Veuillez choisir une autre date ou une autre heure.",
                    "Créneau indisponible",
                    JOptionPane.WARNING_MESSAGE
            );

            lblDisponibilite.setText(
                    "Ce médecin a déjà un rendez-vous sur ce créneau."
            );

            lblDisponibilite.setForeground(Color.RED);

            return;
        }

        JOptionPane.showMessageDialog(
                this,
                message,
                "Erreur",
                JOptionPane.ERROR_MESSAGE
        );
    }

}
