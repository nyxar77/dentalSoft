package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.Medicament;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MedicamentView extends JFrame {

    private final JTextField txtNom = new JTextField(20);
    private final JTextField txtFournisseur = new JTextField(20);
    private final JTextField txtPrixEstime = new JTextField(20);

    private final JButton btnAjouter = new JButton("Ajouter");
    private final JButton btnModifier = new JButton("Modifier");
    private final JButton btnSupprimer = new JButton("Supprimer");
    private final JButton btnVider = new JButton("Vider");

    private final DefaultTableModel tableModel;
    private final JTable table;

    public MedicamentView() {

        setTitle("DentalSoft - Gestion des médicaments");
        setSize(850, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Nom", "Fournisseur", "Prix estimé"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder("Informations du médicament"));

        formPanel.add(new JLabel("Nom :"));
        formPanel.add(txtNom);

        formPanel.add(new JLabel("Fournisseur :"));
        formPanel.add(txtFournisseur);

        formPanel.add(new JLabel("Prix estimé :"));
        formPanel.add(txtPrixEstime);

        JPanel buttonPanel = new JPanel(new FlowLayout());

        buttonPanel.add(btnAjouter);
        buttonPanel.add(btnModifier);
        buttonPanel.add(btnSupprimer);
        buttonPanel.add(btnVider);

        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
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

    public void remplirChamps(String nom, String fournisseur, String prixEstime) {
        txtNom.setText(nom != null ? nom : "");
        txtFournisseur.setText(fournisseur != null ? fournisseur : "");
        txtPrixEstime.setText(prixEstime != null ? prixEstime : "");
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