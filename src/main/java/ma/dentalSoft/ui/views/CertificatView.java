
package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.Certificat;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CertificatView extends JPanel {

    private JTextField txtDate;
    private JTextArea txtContenu;
    private JTextField txtDureeRepos;
    private JTextField txtIdConsultation;

    private JButton btnAjouter;
    private JButton btnModifier;
    private JButton btnSupprimer;
    private JButton btnVider;
    private JButton btnExporterPdf;

    private JTable tableCertificats;
    private DefaultTableModel tableModel;

    public CertificatView() {

        setLayout(new BorderLayout(0, 20));
        Personne6Theme.stylePanel(this);
        setBorder(new EmptyBorder(25, 28, 25, 28));

        // En-tête
        JLabel titre = new JLabel("Certificats médicaux");
        Personne6Theme.styleTitle(titre);

        JLabel sousTitre = new JLabel(
                "Gestion des certificats et des durées de repos."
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
        txtContenu = new JTextArea(4, 20);
        txtContenu.setLineWrap(true);
        txtContenu.setWrapStyleWord(true);
        txtDureeRepos = new JTextField();
        txtIdConsultation = new JTextField();

        Personne6Theme.styleField(txtDate);
        Personne6Theme.styleField(txtDureeRepos);
        Personne6Theme.styleField(txtIdConsultation);

        txtContenu.setBackground(Personne6Theme.PANEL_LIGHT);
        txtContenu.setForeground(Personne6Theme.TEXT);
        txtContenu.setCaretColor(Personne6Theme.CYAN);
        txtContenu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtContenu.setBorder(
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        );
        Personne6Theme.styleTextArea(txtContenu);

        JScrollPane contenuScroll = new JScrollPane(txtContenu);
        Personne6Theme.styleScrollPane(contenuScroll);

        ajouterChamp(formulaire, "Date (AAAA-MM-JJ)", txtDate, 0);
        ajouterChamp(formulaire, "Contenu", contenuScroll, 1);
        ajouterChamp(formulaire, "Durée du repos (jours)", txtDureeRepos, 2);
        ajouterChamp(formulaire, "ID Consultation", txtIdConsultation, 3);

        // Boutons
        btnAjouter = new JButton("Ajouter");
        btnModifier = new JButton("Modifier");
        btnSupprimer = new JButton("Supprimer");
        btnVider = new JButton("Vider");
        btnExporterPdf = new JButton("Exporter PDF");

        Personne6Theme.styleButton(
                btnAjouter, Personne6Theme.TURQUOISE
        );
        Personne6Theme.styleButton(
                btnModifier, Personne6Theme.CYAN
        );
        Personne6Theme.styleButton(
                btnSupprimer, new Color(190, 65, 75)
        );
        Personne6Theme.styleButton(
                btnVider, Personne6Theme.PANEL_LIGHT
        );
        Personne6Theme.styleButton(
                btnExporterPdf, new Color(43, 108, 176)
        );

        btnVider.setForeground(Personne6Theme.TEXT);
        Personne6Theme.styleAccentButton(btnAjouter);
        Personne6Theme.stylePrimaryButton(btnModifier);
        Personne6Theme.styleDangerButton(btnSupprimer);
        Personne6Theme.styleSecondaryButton(btnVider);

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
                new String[]{
                        "ID", "Date", "Contenu",
                        "Durée repos", "ID Consultation"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableCertificats = new JTable(tableModel);
        tableCertificats.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );
        Personne6Theme.styleTable(tableCertificats);

        JScrollPane scrollTable = new JScrollPane(tableCertificats);
        Personne6Theme.styleScrollPane(scrollTable);

        JPanel sectionTable = new JPanel(new BorderLayout(0, 12));
        sectionTable.setOpaque(false);

        JLabel titreTable = new JLabel("Liste des certificats");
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
            Component composant,
            int ligne
    ) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel label = new JLabel(titre);
        Personne6Theme.styleLabel(label);

        gbc.gridx = 0;
        gbc.gridy = ligne;
        gbc.weightx = 0.3;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        panel.add(composant, gbc);
    }

    public JTextField getTxtDate() {
        return txtDate;
    }

    public JTextArea getTxtContenu() {
        return txtContenu;
    }

    public JTextField getTxtDureeRepos() {
        return txtDureeRepos;
    }

    public JTextField getTxtIdConsultation() {
        return txtIdConsultation;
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

    public JTable getTableCertificats() {
        return tableCertificats;
    }

    public void afficherCertificats(List<Certificat> certificats) {
        tableModel.setRowCount(0);

        for (Certificat certificat : certificats) {
            tableModel.addRow(new Object[]{
                    certificat.getId(),
                    certificat.getDate(),
                    certificat.getContenu(),
                    certificat.getDureeRepos(),
                    certificat.getIdConsultation()
            });
        }
    }

    public void remplirChamps(Certificat certificat) {
        txtDate.setText(certificat.getDate().toString());
        txtContenu.setText(certificat.getContenu());
        txtDureeRepos.setText(
                String.valueOf(certificat.getDureeRepos())
        );
        txtIdConsultation.setText(
                String.valueOf(certificat.getIdConsultation())
        );
    }

    public void viderChamps() {
        txtDate.setText("");
        txtContenu.setText("");
        txtDureeRepos.setText("");
        txtIdConsultation.setText("");
        tableCertificats.clearSelection();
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
