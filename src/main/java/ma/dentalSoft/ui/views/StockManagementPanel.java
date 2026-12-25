package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.CategorieFourniture;
import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.domain.MouvementStock;
import ma.dentalSoft.ui.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Panneau de gestion du stock des fournitures.
 * Destiné à être intégré dans InterfaceAdmin et InterfaceSecretaire.
 */
public class StockManagementPanel extends JPanel {

    private static final int COL_QUANTITE = 3;
    private static final int COL_SEUIL = 4;

    private final JLabel lblAlerte = new JLabel();

    private final JTextField txtRecherche = new JTextField(18);
    private final JButton btnRechercher = new JButton("Rechercher");
    private final JButton btnToutAfficher = new JButton("Tout afficher");

    private final JTextField txtNom = new JTextField(20);
    private final JComboBox<CategorieFourniture> cmbCategorie = new JComboBox<>(CategorieFourniture.values());
    private final JTextField txtQuantite = new JTextField(20);
    private final JTextField txtSeuil = new JTextField(20);
    private final JTextField txtFournisseur = new JTextField(20);
    private final JTextField txtPrix = new JTextField(20);

    private final JButton btnAjouter = new JButton("Ajouter");
    private final JButton btnModifier = new JButton("Modifier");
    private final JButton btnSupprimer = new JButton("Supprimer");
    private final JButton btnVider = new JButton("Vider");

    private final JTextField txtQuantiteMouvement = new JTextField(6);
    private final JTextField txtMotif = new JTextField(20);
    private final JButton btnEntree = new JButton("Entrée");
    private final JButton btnSortie = new JButton("Sortie");
    private final JButton btnHistorique = new JButton("Historique");

    private final DefaultTableModel tableModel;
    private final JTable table;

    public StockManagementPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.background());
        setBorder(new EmptyBorder(16, 18, 16, 18));

        // Bandeau d'alerte (caché tant qu'aucune fourniture n'est en stock bas)
        lblAlerte.setOpaque(true);
        lblAlerte.setBackground(Theme.isDark() ? new Color(92, 42, 16) : new Color(254, 243, 199));
        lblAlerte.setForeground(Theme.isDark() ? new Color(254, 215, 170) : new Color(146, 64, 14));
        lblAlerte.setFont(Theme.font(Font.BOLD, 13));
        lblAlerte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.WARNING),
                new EmptyBorder(10, 14, 10, 14)
        ));
        lblAlerte.setVisible(false);

        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Nom", "Catégorie", "Quantité", "Seuil", "Fournisseur", "Prix unitaire"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Personne6Theme.styleTable(table);
        table.setDefaultRenderer(Object.class, new StockBasRenderer());

        Personne6Theme.styleField(txtRecherche);
        Personne6Theme.styleField(txtNom);
        Personne6Theme.styleField(txtQuantite);
        Personne6Theme.styleField(txtSeuil);
        Personne6Theme.styleField(txtFournisseur);
        Personne6Theme.styleField(txtPrix);
        Personne6Theme.styleField(txtQuantiteMouvement);
        Personne6Theme.styleField(txtMotif);

        Personne6Theme.stylePrimaryButton(btnRechercher);
        Personne6Theme.styleSecondaryButton(btnToutAfficher);
        Personne6Theme.styleAccentButton(btnAjouter);
        Personne6Theme.stylePrimaryButton(btnModifier);
        Personne6Theme.styleDangerButton(btnSupprimer);
        Personne6Theme.styleSecondaryButton(btnVider);
        Personne6Theme.styleAccentButton(btnEntree);
        Personne6Theme.styleDangerButton(btnSortie);
        Personne6Theme.styleSecondaryButton(btnHistorique);

        // Recherche
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        recherchePanel.setBackground(Theme.surface());
        recherchePanel.setBorder(BorderFactory.createLineBorder(Theme.border()));
        recherchePanel.add(new JLabel("Nom :"));
        recherchePanel.add(txtRecherche);
        recherchePanel.add(btnRechercher);
        recherchePanel.add(btnToutAfficher);

        // Formulaire
        JPanel formPanel = new JPanel(new GridLayout(6, 2, 10, 8));
        formPanel.setBackground(Theme.surface());
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(Theme.border()),
                        "Informations de la fourniture"),
                new EmptyBorder(8, 12, 8, 12)
        ));
        formPanel.add(new JLabel("Nom :"));
        formPanel.add(txtNom);
        formPanel.add(new JLabel("Catégorie :"));
        formPanel.add(cmbCategorie);
        formPanel.add(new JLabel("Quantité en stock :"));
        formPanel.add(txtQuantite);
        formPanel.add(new JLabel("Seuil d'alerte :"));
        formPanel.add(txtSeuil);
        formPanel.add(new JLabel("Fournisseur :"));
        formPanel.add(txtFournisseur);
        formPanel.add(new JLabel("Prix unitaire :"));
        formPanel.add(txtPrix);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        buttonPanel.setOpaque(false);
        buttonPanel.add(btnVider);
        buttonPanel.add(btnSupprimer);
        buttonPanel.add(btnModifier);
        buttonPanel.add(btnAjouter);

        JPanel mouvementPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        mouvementPanel.setBackground(Theme.surface());
        mouvementPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Theme.border()),
                "Mouvement de stock (sélectionner une fourniture)"));
        mouvementPanel.add(new JLabel("Quantité :"));
        mouvementPanel.add(txtQuantiteMouvement);
        mouvementPanel.add(new JLabel("Motif :"));
        mouvementPanel.add(txtMotif);
        mouvementPanel.add(btnEntree);
        mouvementPanel.add(btnSortie);
        mouvementPanel.add(btnHistorique);

        JPanel southPanel = new JPanel(new BorderLayout(0, 8));
        southPanel.setOpaque(false);
        southPanel.add(buttonPanel, BorderLayout.NORTH);
        southPanel.add(mouvementPanel, BorderLayout.SOUTH);

        JPanel formContainer = new JPanel(new BorderLayout(0, 10));
        formContainer.setOpaque(false);
        formContainer.add(recherchePanel, BorderLayout.NORTH);
        formContainer.add(formPanel, BorderLayout.CENTER);
        formContainer.add(southPanel, BorderLayout.SOUTH);

        JPanel topPanel = new JPanel(new BorderLayout(0, 10));
        topPanel.setOpaque(false);
        topPanel.add(lblAlerte, BorderLayout.NORTH);
        topPanel.add(formContainer, BorderLayout.CENTER);

        JScrollPane tableScroll = new JScrollPane(table);
        Personne6Theme.styleScrollPane(tableScroll);

        add(topPanel, BorderLayout.NORTH);
        add(tableScroll, BorderLayout.CENTER);
    }

    // ---------- Lecture du formulaire ----------

    public String getRecherche() {
        return txtRecherche.getText().trim();
    }

    public String getNom() {
        return txtNom.getText().trim();
    }

    public CategorieFourniture getCategorie() {
        return (CategorieFourniture) cmbCategorie.getSelectedItem();
    }

    public String getQuantite() {
        return txtQuantite.getText().trim();
    }

    public String getSeuil() {
        return txtSeuil.getText().trim();
    }

    public String getFournisseur() {
        return txtFournisseur.getText().trim();
    }

    public String getPrix() {
        return txtPrix.getText().trim();
    }

    // ---------- Accès aux composants (pour le contrôleur) ----------

    public String getQuantiteMouvement() { return txtQuantiteMouvement.getText().trim(); }
    public String getMotif() { return txtMotif.getText().trim(); }
    public JButton getBtnEntree() { return btnEntree; }
    public JButton getBtnSortie() { return btnSortie; }
    public JButton getBtnHistorique() { return btnHistorique; }

    public JButton getBtnRechercher() {
        return btnRechercher;
    }

    public JButton getBtnToutAfficher() {
        return btnToutAfficher;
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

    // ---------- Affichage ----------

    public void afficherFournitures(List<Fourniture> fournitures) {
        tableModel.setRowCount(0);
        for (Fourniture f : fournitures) {
            tableModel.addRow(new Object[]{
                    f.getId(),
                    f.getNom(),
                    f.getCategorie(),
                    f.getQuantiteStock(),
                    f.getSeuilAlerte(),
                    f.getFournisseur(),
                    f.getPrixUnitaire()
            });
        }
    }

    public void afficherAlerte(List<Fourniture> stockBas) {
        if (stockBas == null || stockBas.isEmpty()) {
            lblAlerte.setVisible(false);
            return;
        }
        String noms = stockBas.stream().map(Fourniture::getNom).collect(Collectors.joining(", "));
        lblAlerte.setText("Alerte stock bas (" + stockBas.size() + ") : " + noms);
        lblAlerte.setVisible(true);
    }

    public void remplirChamps(Fourniture f) {
        txtNom.setText(f.getNom());
        cmbCategorie.setSelectedItem(f.getCategorie());
        txtQuantite.setText(String.valueOf(f.getQuantiteStock()));
        txtSeuil.setText(String.valueOf(f.getSeuilAlerte()));
        txtFournisseur.setText(f.getFournisseur() == null ? "" : f.getFournisseur());
        txtPrix.setText(f.getPrixUnitaire() == null ? "" : f.getPrixUnitaire().toPlainString());
    }

    public void viderChamps() {
        txtNom.setText("");
        cmbCategorie.setSelectedIndex(0);
        txtQuantite.setText("");
        txtSeuil.setText("");
        txtFournisseur.setText("");
        txtPrix.setText("");
        table.clearSelection();
    }

    public void viderMouvement() {
        txtQuantiteMouvement.setText("");
        txtMotif.setText("");
    }

    /** Affiche l'historique des mouvements dans une fenêtre de dialogue. */
    public void afficherHistorique(String titre, List<MouvementStock> mouvements) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Date", "Type", "Quantité", "Motif", "ID fourniture", "ID utilisateur"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (MouvementStock m : mouvements) {
            model.addRow(new Object[]{
                    m.getDateMouvement() == null ? "" : m.getDateMouvement().format(format),
                    m.getType(),
                    m.getQuantite(),
                    m.getMotif(),
                    m.getIdFourniture(),
                    m.getIdUser()
            });
        }

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), titre, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(new JScrollPane(new JTable(model)));
        dialog.setSize(750, 400);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    public void afficherMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    public boolean confirmer(String message) {
        return JOptionPane.showConfirmDialog(
                this, message, "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Colore en rouge les lignes dont quantité <= seuil. */
    private final class StockBasRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
            if (c instanceof JLabel lbl) {
                lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
            }
            if (!isSelected) {
                int quantite = ((Number) tableModel.getValueAt(row, COL_QUANTITE)).intValue();
                int seuil = ((Number) tableModel.getValueAt(row, COL_SEUIL)).intValue();
                if (quantite <= seuil) {
                    c.setBackground(Theme.isDark() ? new Color(110, 28, 34) : new Color(254, 226, 226));
                    c.setForeground(Theme.isDark() ? new Color(254, 202, 202) : new Color(153, 27, 27));
                } else {
                    c.setBackground(row % 2 == 0 ? Theme.surface() : Theme.surfaceAlt());
                    c.setForeground(Theme.text());
                }
            }
            return c;
        }
    }
}