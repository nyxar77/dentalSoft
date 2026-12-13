package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.CategorieFourniture;
import ma.dentalSoft.domain.Fourniture;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Panneau de gestion du stock (Personne 3).
 * L'API publique est identique a l'ancienne version : FournitureController ne change pas.
 */
public class StockManagementPanel extends JPanel {

    // ---- Palette ----
    private static final Color BG = new Color(244, 246, 250);
    private static final Color CARD = Color.WHITE;
    private static final Color BORDER = new Color(226, 230, 238);
    private static final Color TEXT = new Color(30, 41, 59);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color PRIMARY = new Color(37, 99, 235);
    private static final Color WARNING = new Color(217, 119, 6);
    private static final Color DANGER = new Color(220, 38, 38);
    private static final Color NEUTRAL = new Color(100, 116, 139);
    private static final Color ROW_ALT = new Color(249, 250, 252);
    private static final Color ROW_LOW = new Color(254, 242, 242);
    private static final Color ROW_LOW_TEXT = new Color(153, 27, 27);
    private static final Color ROW_SELECTED = new Color(219, 234, 254);

    private static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    private static final int COL_ID = 0;
    private static final int COL_QUANTITE = 3;
    private static final int COL_SEUIL = 4;
    private static final int COL_PRIX = 6;

    // ---- KPI ----
    private final JLabel lblTotal = new JLabel("0");
    private final JLabel lblStockBas = new JLabel("0");
    private final JLabel lblValeur = new JLabel("0.00 DH");

    // ---- Alerte ----
    private final JLabel lblAlerte = new JLabel();
    private final JPanel alertWrap = new JPanel(new BorderLayout());

    // ---- Recherche ----
    private final JTextField txtRecherche = new JTextField(18);
    private final JButton btnRechercher = new RoundedButton("Rechercher", PRIMARY);
    private final JButton btnToutAfficher = new RoundedButton("Tout afficher", NEUTRAL);

    // ---- Formulaire ----
    private final JTextField txtNom = new JTextField();
    private final JComboBox<CategorieFourniture> cmbCategorie = new JComboBox<>(CategorieFourniture.values());
    private final JTextField txtQuantite = new JTextField();
    private final JTextField txtSeuil = new JTextField();
    private final JTextField txtFournisseur = new JTextField();
    private final JTextField txtPrix = new JTextField();

    private final JButton btnAjouter = new RoundedButton("Ajouter", PRIMARY);
    private final JButton btnModifier = new RoundedButton("Modifier", WARNING);
    private final JButton btnSupprimer = new RoundedButton("Supprimer", DANGER);
    private final JButton btnVider = new RoundedButton("Vider", NEUTRAL);

    // ---- Table ----
    private final DefaultTableModel tableModel;
    private final JTable table;

    public StockManagementPanel() {
        setLayout(new BorderLayout(16, 16));
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Nom", "Catégorie", "Quantité", "Seuil", "Fournisseur", "Prix unitaire"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        configurerTable();

        add(construireEntete(), BorderLayout.NORTH);
        add(construireCarteTable(), BorderLayout.CENTER);
        add(construireCarteFormulaire(), BorderLayout.EAST);
    }

    // =====================================================================
    //  Construction de l'interface
    // =====================================================================

    private JPanel construireEntete() {
        JPanel entete = new JPanel(new BorderLayout(0, 14));
        entete.setOpaque(false);

        JPanel titres = new JPanel(new GridLayout(2, 1));
        titres.setOpaque(false);
        JLabel titre = new JLabel("Gestion du stock");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titre.setForeground(TEXT);
        JLabel sousTitre = new JLabel("Fournitures, consommables et alertes de réapprovisionnement");
        sousTitre.setFont(FONT);
        sousTitre.setForeground(MUTED);
        titres.add(titre);
        titres.add(sousTitre);

        JPanel kpis = new JPanel(new GridLayout(1, 3, 14, 0));
        kpis.setOpaque(false);
        kpis.add(creerCarteKpi("Fournitures affichées", lblTotal, PRIMARY));
        kpis.add(creerCarteKpi("En stock bas", lblStockBas, DANGER));
        kpis.add(creerCarteKpi("Valeur du stock", lblValeur, new Color(22, 163, 74)));

        lblAlerte.setFont(FONT_BOLD);
        lblAlerte.setOpaque(true);
        lblAlerte.setBackground(ROW_LOW);
        lblAlerte.setForeground(ROW_LOW_TEXT);
        lblAlerte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, DANGER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        alertWrap.setOpaque(false);
        alertWrap.add(lblAlerte, BorderLayout.CENTER);
        alertWrap.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        alertWrap.setVisible(false);

        JPanel kpiEtAlerte = new JPanel(new BorderLayout(0, 12));
        kpiEtAlerte.setOpaque(false);
        kpiEtAlerte.add(kpis, BorderLayout.NORTH);
        kpiEtAlerte.add(alertWrap, BorderLayout.CENTER);

        entete.add(titres, BorderLayout.NORTH);
        entete.add(kpiEtAlerte, BorderLayout.CENTER);
        return entete;
    }

    private JPanel creerCarteKpi(String libelle, JLabel valeur, Color accent) {
        JPanel carte = new JPanel(new BorderLayout(0, 4));
        carte.setBackground(CARD);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
                        BorderFactory.createEmptyBorder(12, 14, 12, 14))));

        JLabel lbl = new JLabel(libelle);
        lbl.setFont(FONT);
        lbl.setForeground(MUTED);
        valeur.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valeur.setForeground(TEXT);

        carte.add(lbl, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private JPanel construireCarteTable() {
        JPanel carte = new JPanel(new BorderLayout(0, 10));
        carte.setBackground(CARD);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));

        styliserChamp(txtRecherche);
        txtRecherche.addActionListener(e -> btnRechercher.doClick());

        JLabel lbl = new JLabel("Rechercher par nom");
        lbl.setFont(FONT_BOLD);
        lbl.setForeground(TEXT);

        JPanel recherche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        recherche.setOpaque(false);
        recherche.add(lbl);
        recherche.add(txtRecherche);
        recherche.add(btnRechercher);
        recherche.add(btnToutAfficher);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(CARD);

        carte.add(recherche, BorderLayout.NORTH);
        carte.add(scroll, BorderLayout.CENTER);
        return carte;
    }

    private JPanel construireCarteFormulaire() {
        JPanel carte = new JPanel(new BorderLayout(0, 14));
        carte.setBackground(CARD);
        carte.setPreferredSize(new Dimension(330, 0));
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));

        JLabel titre = new JLabel("Informations de la fourniture");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titre.setForeground(TEXT);

        styliserChamp(txtNom);
        styliserChamp(txtQuantite);
        styliserChamp(txtSeuil);
        styliserChamp(txtFournisseur);
        styliserChamp(txtPrix);
        cmbCategorie.setFont(FONT);
        cmbCategorie.setBackground(Color.WHITE);

        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        int row = 0;
        row = ajouterChamp(champs, row, "Nom", txtNom);
        row = ajouterChamp(champs, row, "Catégorie", cmbCategorie);
        row = ajouterChamp(champs, row, "Quantité en stock", txtQuantite);
        row = ajouterChamp(champs, row, "Seuil d'alerte", txtSeuil);
        row = ajouterChamp(champs, row, "Fournisseur", txtFournisseur);
        ajouterChamp(champs, row, "Prix unitaire (DH)", txtPrix);

        JPanel boutons = new JPanel(new GridLayout(2, 2, 8, 8));
        boutons.setOpaque(false);
        boutons.add(btnAjouter);
        boutons.add(btnModifier);
        boutons.add(btnSupprimer);
        boutons.add(btnVider);

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(champs, BorderLayout.NORTH);

        carte.add(titre, BorderLayout.NORTH);
        carte.add(haut, BorderLayout.CENTER);
        carte.add(boutons, BorderLayout.SOUTH);
        return carte;
    }

    private int ajouterChamp(JPanel parent, int row, String libelle, JComponent champ) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JLabel lbl = new JLabel(libelle);
        lbl.setFont(FONT_BOLD);
        lbl.setForeground(MUTED);

        c.gridy = row;
        c.insets = new Insets(row == 0 ? 0 : 10, 0, 4, 0);
        parent.add(lbl, c);

        c.gridy = row + 1;
        c.insets = new Insets(0, 0, 0, 0);
        parent.add(champ, c);
        return row + 2;
    }

    private void styliserChamp(JTextField champ) {
        champ.setFont(FONT);
        champ.setForeground(TEXT);
        Border normal = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
        Border focus = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
        champ.setBorder(normal);
        champ.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                champ.setBorder(focus);
            }

            @Override
            public void focusLost(FocusEvent e) {
                champ.setBorder(normal);
            }
        });
    }

    private void configurerTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(34);
        table.setFont(FONT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(238, 241, 246));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new StockRenderer());

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 36));
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean sel, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, sel, focus, row, column);
                setBackground(new Color(241, 245, 249));
                setForeground(MUTED);
                setFont(FONT_BOLD);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                setHorizontalAlignment(
                        column == COL_QUANTITE || column == COL_SEUIL || column == COL_PRIX
                                ? SwingConstants.RIGHT
                                : column == COL_ID ? SwingConstants.CENTER : SwingConstants.LEFT);
                return this;
            }
        };
        header.setDefaultRenderer(headerRenderer);

        int[] largeurs = {50, 220, 120, 80, 70, 150, 110};
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
    }

    // =====================================================================
    //  API publique (inchangee : utilisee par FournitureController)
    // =====================================================================

    public String getRecherche() { return txtRecherche.getText().trim(); }
    public String getNom() { return txtNom.getText().trim(); }
    public CategorieFourniture getCategorie() { return (CategorieFourniture) cmbCategorie.getSelectedItem(); }
    public String getQuantite() { return txtQuantite.getText().trim(); }
    public String getSeuil() { return txtSeuil.getText().trim(); }
    public String getFournisseur() { return txtFournisseur.getText().trim(); }
    public String getPrix() { return txtPrix.getText().trim(); }

    public JButton getBtnRechercher() { return btnRechercher; }
    public JButton getBtnToutAfficher() { return btnToutAfficher; }
    public JButton getBtnAjouter() { return btnAjouter; }
    public JButton getBtnModifier() { return btnModifier; }
    public JButton getBtnSupprimer() { return btnSupprimer; }
    public JButton getBtnVider() { return btnVider; }
    public JTable getTable() { return table; }

    public void afficherFournitures(List<Fourniture> fournitures) {
        tableModel.setRowCount(0);
        BigDecimal valeur = BigDecimal.ZERO;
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
            if (f.getPrixUnitaire() != null && f.getQuantiteStock() != null) {
                valeur = valeur.add(f.getPrixUnitaire().multiply(BigDecimal.valueOf(f.getQuantiteStock())));
            }
        }
        lblTotal.setText(String.valueOf(fournitures.size()));
        lblValeur.setText(valeur.setScale(2, RoundingMode.HALF_UP).toPlainString() + " DH");
    }

    public void afficherAlerte(List<Fourniture> stockBas) {
        if (stockBas == null || stockBas.isEmpty()) {
            alertWrap.setVisible(false);
            lblStockBas.setText("0");
            return;
        }
        String noms = stockBas.stream().map(Fourniture::getNom).collect(Collectors.joining(", "));
        lblAlerte.setText("<html>Alerte stock bas (" + stockBas.size() + ") : "
                + echapper(noms) + "</html>");
        lblStockBas.setText(String.valueOf(stockBas.size()));
        alertWrap.setVisible(true);
        revalidate();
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

    private static String echapper(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // =====================================================================
    //  Composants internes
    // =====================================================================

    /** Rendu des lignes : zebra, ligne rouge si quantite <= seuil, alignement des nombres. */
    private final class StockRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(t, value, isSelected, false, row, column);
            int modelRow = t.convertRowIndexToModel(row);

            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            setFont(FONT);

            if (value instanceof BigDecimal bd && column == COL_PRIX) {
                setText(bd.setScale(2, RoundingMode.HALF_UP).toPlainString() + " DH");
            }

            if (column == COL_QUANTITE || column == COL_SEUIL || column == COL_PRIX) {
                setHorizontalAlignment(SwingConstants.RIGHT);
            } else if (column == COL_ID) {
                setHorizontalAlignment(SwingConstants.CENTER);
            } else {
                setHorizontalAlignment(SwingConstants.LEFT);
            }

            boolean bas = estStockBas(modelRow);
            if (isSelected) {
                setBackground(ROW_SELECTED);
                setForeground(TEXT);
            } else if (bas) {
                setBackground(ROW_LOW);
                setForeground(ROW_LOW_TEXT);
            } else {
                setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                setForeground(TEXT);
            }
            if (bas && column == COL_QUANTITE) {
                setFont(FONT_BOLD);
            }
            return this;
        }
    }

    private boolean estStockBas(int modelRow) {
        Object q = tableModel.getValueAt(modelRow, COL_QUANTITE);
        Object s = tableModel.getValueAt(modelRow, COL_SEUIL);
        if (!(q instanceof Number) || !(s instanceof Number)) {
            return false;
        }
        return ((Number) q).intValue() <= ((Number) s).intValue();
    }

    /** Bouton arrondi, plat, avec effet survol / clic. */
    private static final class RoundedButton extends JButton {
        private final Color base;

        RoundedButton(String text, Color base) {
            super(text);
            this.base = base;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setForeground(Color.WHITE);
            setFont(FONT_BOLD);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = base;
            if (!isEnabled()) {
                c = new Color(203, 213, 225);
            } else if (getModel().isPressed()) {
                c = base.darker();
            } else if (getModel().isRollover()) {
                c = base.brighter();
            }
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}