
package ma.dentalSoft.ui.panels;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.ui.controllers.RDVController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class RdvBookingPanel extends JPanel {

    private final RDVController controller;

    private final JTextField txtDate = new JTextField(12);
    private final JTextField txtHeure = new JTextField(12);
    private final JTextField txtMotif = new JTextField(20);
    private final JTextField txtSecretaire = new JTextField(12);
    private final JTextField txtMedecin = new JTextField(12);
    private final JTextField txtDossier = new JTextField(12);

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

    public RdvBookingPanel(RDVController controller) {

        if (controller == null) {
            throw new IllegalArgumentException(
                    "Le contrôleur RDV ne peut pas être null."
            );
        }

        this.controller = controller;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(createFormPanel(), BorderLayout.NORTH);
        add(createTablePanel(), BorderLayout.CENTER);
        add(createButtonPanel(), BorderLayout.SOUTH);

        configureEvents();
        actualiserTableau();
    }

    // ==========================================
    // FORMULAIRE
    // ==========================================

    private JPanel createFormPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                "Informations du rendez-vous"
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        ajouterChamp(panel, gbc, 0, 0, "Date (AAAA-MM-JJ)", txtDate);
        ajouterChamp(panel, gbc, 2, 0, "Heure (HH:MM)", txtHeure);

        ajouterChamp(panel, gbc, 0, 1, "Motif", txtMotif);
        ajouterChamp(panel, gbc, 0, 2, "ID Secrétaire", txtSecretaire);

        ajouterChamp(panel, gbc, 2, 2, "ID Médecin", txtMedecin);
        ajouterChamp(panel, gbc, 0, 3, "ID Dossier médical", txtDossier);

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

    // ==========================================
    // TABLEAU DES RENDEZ-VOUS
    // ==========================================

    private JScrollPane createTablePanel() {

        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        table.setRowHeight(25);
        table.getTableHeader().setReorderingAllowed(false);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                remplirFormulaireDepuisTableau();
            }
        });

        return new JScrollPane(table);
    }

    // ==========================================
    // BOUTONS
    // ==========================================

    private JPanel createButtonPanel() {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER));

        panel.add(btnAjouter);
        panel.add(btnModifier);
        panel.add(btnConfirmer);
        panel.add(btnAnnuler);
        panel.add(btnActualiser);
        panel.add(btnVider);

        return panel;
    }

    // ==========================================
    // GESTION DES EVENEMENTS
    // ==========================================

    private void configureEvents() {

        btnAjouter.addActionListener(e -> ajouterRendezVous());

        btnModifier.addActionListener(e -> modifierRendezVous());

        btnConfirmer.addActionListener(e -> changerStatut(true));

        btnAnnuler.addActionListener(e -> changerStatut(false));

        btnActualiser.addActionListener(e -> actualiserTableau());

        btnVider.addActionListener(e -> viderFormulaire());
    }

    // ==========================================
    // CREATION D'UN RENDEZ-VOUS
    // ==========================================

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

    // ==========================================
    // MODIFICATION D'UN RENDEZ-VOUS
    // ==========================================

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

    // ==========================================
    // CONFIRMATION ET ANNULATION
    // ==========================================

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

    // ==========================================
    // CONSTRUCTION DE L'OBJET RDV
    // ==========================================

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

    // ==========================================
    // ACTUALISATION DU TABLEAU
    // ==========================================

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

    // ==========================================
    // REMPLISSAGE DU FORMULAIRE
    // ==========================================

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

        } catch (Exception e) {
            afficherErreur(e);
        }
    }

    // ==========================================
    // RECUPERATION DE L'IDENTIFIANT SELECTIONNE
    // ==========================================

    private Long getSelectedRdvId() {

        int ligne = table.getSelectedRow();

        if (ligne < 0) {
            return null;
        }

        return Long.parseLong(
                tableModel.getValueAt(ligne, 0).toString()
        );
    }

    // ==========================================
    // VIDAGE DU FORMULAIRE
    // ==========================================

    private void viderFormulaire() {

        txtDate.setText("");
        txtHeure.setText("");
        txtMotif.setText("");
        txtSecretaire.setText("");
        txtMedecin.setText("");
        txtDossier.setText("");

        table.clearSelection();
    }

    // ==========================================
    // MESSAGES
    // ==========================================

    private void afficherMessage(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Gestion des rendez-vous",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void afficherErreur(Exception e) {

        String message = e.getMessage();

        JOptionPane.showMessageDialog(
                this,
                message == null ? "Une erreur est survenue." : message,
                "Erreur",
                JOptionPane.ERROR_MESSAGE
        );
    }
}

