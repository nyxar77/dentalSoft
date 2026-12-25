
package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.Ordonnance;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class OrdonnanceView extends JPanel {

    private JTextField txtDate;
    private JTextField txtIdConsultation;

    private JButton btnAjouter;
    private JButton btnModifier;
    private JButton btnSupprimer;
    private JButton btnVider;
    private JButton btnExporterPdf;

    private JTable table;
    private DefaultTableModel tableModel;

    public OrdonnanceView() {

        setLayout(new BorderLayout(0, 20));
        Personne6Theme.stylePanel(this);
        setBorder(new EmptyBorder(25, 28, 25, 28));

        // En-tête
        JLabel titre = new JLabel("Ordonnances");
        Personne6Theme.styleTitle(titre);

        JLabel sousTitre = new JLabel(
                "Création et gestion des ordonnances médicales."
        );
        Personne6Theme.styleSubtitle(sousTitre);

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 6));
        header.setOpaque(false);
        header.add(titre);
        header.add(sousTitre);

        // Formulaire
        JPanel formulaire = new JPanel(new GridBagLayout());
        Personne6Theme.styleCard(formulaire);

        txtDate = new JTextField();
        txtIdConsultation = new JTextField();

        Personne6Theme.styleField(txtDate);
        Personne6Theme.styleField(txtIdConsultation);

        ajouterChamp(formulaire, "Date (AAAA-MM-JJ)", txtDate, 0);
        ajouterChamp(formulaire, "ID Consultation", txtIdConsultation, 1);

        // Boutons
        btnAjouter = new JButton("Ajouter");
        btnModifier = new JButton("Modifier");
        btnSupprimer = new JButton("Supprimer");
        btnVider = new JButton("Vider");
        btnExporterPdf = new JButton("Exporter PDF");

        Personne6Theme.styleButton(
                btnAjouter, Personne6Theme.TURQUOISE);

        Personne6Theme.styleButton(
                btnModifier, Personne6Theme.CYAN);

        Personne6Theme.styleButton(
                btnSupprimer, new Color(190, 65, 75));

        Personne6Theme.styleButton(
                btnVider, Personne6Theme.PANEL_LIGHT);

        btnVider.setForeground(Personne6Theme.TEXT);
        Personne6Theme.styleAccentButton(btnAjouter);
        Personne6Theme.stylePrimaryButton(btnModifier);
        Personne6Theme.styleDangerButton(btnSupprimer);
        Personne6Theme.styleSecondaryButton(btnVider);

        Personne6Theme.styleButton(
                btnExporterPdf, new Color(43, 108, 176)
        );

        JPanel boutons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 5)
        );
        boutons.setOpaque(false);

        boutons.add(btnExporterPdf);
        boutons.add(btnVider);
        boutons.add(btnSupprimer);
        boutons.add(btnModifier);
        boutons.add(btnAjouter);

        JPanel sectionFormulaire = new JPanel(
                new BorderLayout(0, 12)
        );
        sectionFormulaire.setOpaque(false);
        sectionFormulaire.add(formulaire, BorderLayout.CENTER);
        sectionFormulaire.add(boutons, BorderLayout.SOUTH);

        // Tableau
        tableModel = new DefaultTableModel(
                new String[]{"ID", "Date", "ID Consultation"},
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

        JScrollPane scrollTable = new JScrollPane(table);
        Personne6Theme.styleScrollPane(scrollTable);

        JPanel sectionTable = new JPanel(new BorderLayout(0, 12));
        sectionTable.setOpaque(false);

        JLabel titreTable = new JLabel("Liste des ordonnances");
        Personne6Theme.styleSectionTitle(titreTable);

        sectionTable.add(titreTable, BorderLayout.NORTH);
        sectionTable.add(scrollTable, BorderLayout.CENTER);

        // Assemblage
        JPanel partieSuperieure = new JPanel(
                new BorderLayout(0, 20)
        );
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

    // Getters
    public String getDate() {
        return txtDate.getText().trim();
    }

    public String getIdConsultation() {
        return txtIdConsultation.getText().trim();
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

    public JButton getBtnExporterPdf() {
        return btnExporterPdf;
    }

    public JTable getTable() {
        return table;
    }

    // Affichage des ordonnances
    public void afficherOrdonnances(List<Ordonnance> ordonnances) {
        tableModel.setRowCount(0);

        for (Ordonnance ordonnance : ordonnances) {
            tableModel.addRow(new Object[]{
                    ordonnance.getId(),
                    ordonnance.getDate(),
                    ordonnance.getIdConsultation()
            });
        }
    }

    public void remplirChamps(String date, String idConsultation) {
        txtDate.setText(date);
        txtIdConsultation.setText(idConsultation);
    }

    public void viderChamps() {
        txtDate.setText("");
        txtIdConsultation.setText("");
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
