
package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.Prescription;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class PrescriptionView extends JPanel {

    private final JTextField txtPosologie = new JTextField(20);
    private final JTextField txtIdOrdonnance = new JTextField(20);
    private final JTextField txtIdMedicament = new JTextField(20);

    private final JButton btnAjouter = new JButton("Ajouter");
    private final JButton btnModifier = new JButton("Modifier");
    private final JButton btnSupprimer = new JButton("Supprimer");
    private final JButton btnVider = new JButton("Vider");

    private final DefaultTableModel tableModel;
    private final JTable table;

    public PrescriptionView() {

        setLayout(new BorderLayout(0, 20));
        setBackground(Personne6Theme.BACKGROUND);
        setBorder(new EmptyBorder(25, 28, 25, 28));

        // En-tête
        JLabel titre = new JLabel("Prescriptions médicales");
        Personne6Theme.styleTitle(titre);

        JLabel sousTitre = new JLabel(
                "Gestion des médicaments prescrits et de leurs posologies."
        );
        sousTitre.setForeground(Personne6Theme.MUTED);

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 6));
        header.setOpaque(false);
        header.add(titre);
        header.add(sousTitre);

        // Formulaire
        JPanel formulaire = new JPanel(new GridBagLayout());
        Personne6Theme.styleCard(formulaire);

        Personne6Theme.styleField(txtPosologie);
        Personne6Theme.styleField(txtIdOrdonnance);
        Personne6Theme.styleField(txtIdMedicament);

        ajouterChamp(formulaire, "Posologie", txtPosologie, 0);
        ajouterChamp(formulaire, "ID Ordonnance", txtIdOrdonnance, 1);
        ajouterChamp(formulaire, "ID Médicament", txtIdMedicament, 2);

        // Boutons
        Personne6Theme.styleButton(btnAjouter, Personne6Theme.TURQUOISE);
        Personne6Theme.styleButton(btnModifier, Personne6Theme.CYAN);
        Personne6Theme.styleButton(btnSupprimer, new Color(190, 65, 75));
        Personne6Theme.styleButton(btnVider, Personne6Theme.PANEL_LIGHT);
        btnVider.setForeground(Personne6Theme.TEXT);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        boutons.setOpaque(false);
        boutons.add(btnVider);
        boutons.add(btnSupprimer);
        boutons.add(btnModifier);
        boutons.add(btnAjouter);

        JPanel sectionFormulaire = new JPanel(new BorderLayout(0, 12));
        sectionFormulaire.setOpaque(false);
        sectionFormulaire.add(formulaire, BorderLayout.CENTER);
        sectionFormulaire.add(boutons, BorderLayout.SOUTH);

        // Tableau
        tableModel = new DefaultTableModel(
                new Object[]{
                        "ID", "Posologie", "ID Ordonnance", "ID Médicament"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Personne6Theme.styleTable(table);

        JScrollPane scrollTable = new JScrollPane(table);
        scrollTable.setBorder(Personne6Theme.cardBorder());
        scrollTable.getViewport().setBackground(Personne6Theme.PANEL);

        JPanel sectionTable = new JPanel(new BorderLayout(0, 12));

        JLabel titreTable = new JLabel("Liste des prescriptions");
        titreTable.setForeground(Personne6Theme.TEXT);
        titreTable.setFont(new Font("Segoe UI", Font.BOLD, 16));

        sectionTable.setOpaque(false);
        sectionTable.add(titreTable, BorderLayout.NORTH);
        sectionTable.add(scrollTable, BorderLayout.CENTER);

        // Assemblage
        JPanel partieSuperieure = new JPanel(new BorderLayout(0, 20));
        partieSuperieure.setOpaque(false);
        partieSuperieure.add(header, BorderLayout.NORTH);
        partieSuperieure.add(sectionFormulaire, BorderLayout.CENTER);

        add(partieSuperieure, BorderLayout.NORTH);
        add(sectionTable, BorderLayout.CENTER);
    }

    private void ajouterChamp(
            JPanel panel,
            String titre,
            JTextField field,
            int ligne
    ) {
        JLabel label = new JLabel(titre);
        Personne6Theme.styleLabel(label);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = ligne;
        gbc.weightx = 0.3;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        panel.add(field, gbc);
    }

    public String getPosologie() {
        return txtPosologie.getText().trim();
    }

    public String getIdOrdonnance() {
        return txtIdOrdonnance.getText().trim();
    }

    public String getIdMedicament() {
        return txtIdMedicament.getText().trim();
    }

    public JButton getBtnAjouter() {
        return btnAjouter;
    }

    public JButton getBtnModifier() {
        return btnModifier;
    }

    public JButton getBtnSupprimer() {
        return btnSupprimer;
    }

    public JButton getBtnVider() {
        return btnVider;
    }

    public JTable getTable() {
        return table;
    }

    public void afficherPrescriptions(List<Prescription> prescriptions) {
        tableModel.setRowCount(0);

        for (Prescription prescription : prescriptions) {
            tableModel.addRow(new Object[]{
                    prescription.getId(),
                    prescription.getPosologie(),
                    prescription.getIdOrdonnance(),
                    prescription.getIdMedicament()
            });
        }
    }

    public void remplirChamps(
            String posologie,
            String idOrdonnance,
            String idMedicament
    ) {
        txtPosologie.setText(posologie);
        txtIdOrdonnance.setText(idOrdonnance);
        txtIdMedicament.setText(idMedicament);
    }

    public void viderChamps() {
        txtPosologie.setText("");
        txtIdOrdonnance.setText("");
        txtIdMedicament.setText("");
        table.clearSelection();
    }

    public void afficherMessage(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Erreur",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
