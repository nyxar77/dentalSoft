
package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.Medicament;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MedicamentCatalogPanel extends JPanel {

    private final JTextField txtNom = new JTextField(20);
    private final JTextField txtFournisseur = new JTextField(20);
    private final JTextField txtPrixEstime = new JTextField(20);

    private final JButton btnAjouter = new JButton("Ajouter");
    private final JButton btnModifier = new JButton("Modifier");
    private final JButton btnSupprimer = new JButton("Supprimer");
    private final JButton btnVider = new JButton("Vider");

    private final DefaultTableModel tableModel;
    private final JTable table;

    public MedicamentCatalogPanel() {

        setLayout(new BorderLayout(0, 20));
        setBackground(Personne6Theme.BACKGROUND);
        setBorder(new EmptyBorder(25, 28, 25, 28));

        // En-tête
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Catalogue des médicaments");
        Personne6Theme.styleTitle(title);

        JLabel subtitle = new JLabel(
                "Gérez les références et les informations des médicaments."
        );
        subtitle.setForeground(Personne6Theme.MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 6));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(subtitle);

        header.add(titles, BorderLayout.WEST);

        // Formulaire
        JPanel formPanel = new JPanel(new GridBagLayout());
        Personne6Theme.styleCard(formPanel);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        ajouterChamp(formPanel, gbc, "Nom du médicament", txtNom, 0);
        ajouterChamp(formPanel, gbc, "Fournisseur", txtFournisseur, 1);
        ajouterChamp(formPanel, gbc, "Prix estimé (MAD)", txtPrixEstime, 2);

        // Boutons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        buttonPanel.setOpaque(false);

        Personne6Theme.styleButton(btnAjouter, Personne6Theme.TURQUOISE);
        Personne6Theme.styleButton(btnModifier, Personne6Theme.CYAN);
        Personne6Theme.styleButton(btnSupprimer, new Color(190, 65, 75));
        Personne6Theme.styleButton(btnVider, Personne6Theme.PANEL_LIGHT);

        btnVider.setForeground(Personne6Theme.TEXT);

        buttonPanel.add(btnVider);
        buttonPanel.add(btnSupprimer);
        buttonPanel.add(btnModifier);
        buttonPanel.add(btnAjouter);

        JPanel formSection = new JPanel(new BorderLayout(0, 12));
        formSection.setOpaque(false);
        formSection.add(formPanel, BorderLayout.CENTER);
        formSection.add(buttonPanel, BorderLayout.SOUTH);

        // Tableau
        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Nom", "Fournisseur", "Prix estimé (MAD)"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Personne6Theme.styleTable(table);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(Personne6Theme.cardBorder());
        scrollPane.getViewport().setBackground(Personne6Theme.PANEL);
        scrollPane.setBackground(Personne6Theme.PANEL);

        JPanel tablePanel = new JPanel(new BorderLayout(0, 12));
        tablePanel.setOpaque(false);

        JLabel tableTitle = new JLabel("Liste des médicaments");
        tableTitle.setForeground(Personne6Theme.TEXT);
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));

        tablePanel.add(tableTitle, BorderLayout.NORTH);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        // Assemblage
        JPanel top = new JPanel(new BorderLayout(0, 20));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(formSection, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(tablePanel, BorderLayout.CENTER);
    }

    private void ajouterChamp(
            JPanel panel,
            GridBagConstraints gbc,
            String titre,
            JTextField field,
            int ligne
    ) {
        JLabel label = new JLabel(titre);
        Personne6Theme.styleLabel(label);

        Personne6Theme.styleField(field);

        gbc.gridx = 0;
        gbc.gridy = ligne;
        gbc.weightx = 0.3;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        panel.add(field, gbc);
    }

    public String getNom() {
        return txtNom.getText().trim();
    }

    public String getFournisseur() {
        return txtFournisseur.getText().trim();
    }

    public String getPrixEstime() {
        return txtPrixEstime.getText().trim();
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

    public void afficherMedicaments(List<Medicament> medicaments) {

        tableModel.setRowCount(0);

        for (Medicament medicament : medicaments) {
            tableModel.addRow(new Object[]{
                    medicament.getId(),
                    medicament.getNom(),
                    medicament.getFournisseur(),
                    medicament.getPrixEstime()
            });
        }
    }

    public void remplirChamps(
            String nom,
            String fournisseur,
            String prixEstime
    ) {
        txtNom.setText(nom);
        txtFournisseur.setText(fournisseur);
        txtPrixEstime.setText(prixEstime);
    }

    public void viderChamps() {
        txtNom.setText("");
        txtFournisseur.setText("");
        txtPrixEstime.setText("");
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
