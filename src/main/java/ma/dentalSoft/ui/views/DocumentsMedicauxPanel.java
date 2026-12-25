package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.DocumentMedical;
import ma.dentalSoft.domain.TypeDocument;
import ma.dentalSoft.ui.palette.Theme;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Panneau de gestion des documents et radiographies d'un dossier médical.
 * Destiné à InterfaceMedecin.
 */
public class DocumentsMedicauxPanel extends JPanel {

    /** Données saisies dans la fenêtre d'import / de modification. */
    public record DocumentSaisie(Path fichier, String titre, TypeDocument type, String description) {
    }

    private static final Set<String> EXTENSIONS_IMAGES = Set.of("png", "jpg", "jpeg", "gif", "bmp");
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int APERCU_MAX = 380;

    private final JTextField txtIdDm = new JTextField(8);
    private final JButton btnCharger = new JButton("Charger");

    private final JTextField txtRecherche = new JTextField(18);
    private final JComboBox<TypeDocument> cmbTypeFiltre = new JComboBox<>(new DefaultComboBoxModel<>());
    private final JButton btnRechercher = new JButton("Rechercher");

    private final JButton btnImporter = new JButton("Importer");
    private final JButton btnModifier = new JButton("Modifier");
    private final JButton btnSupprimer = new JButton("Supprimer");
    private final JButton btnOuvrir = new JButton("Ouvrir");

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JLabel lblApercu = new JLabel("", SwingConstants.CENTER);

    public DocumentsMedicauxPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.background());
        setBorder(new EmptyBorder(16, 18, 16, 18));

        Personne6Theme.styleField(txtIdDm);
        Personne6Theme.styleField(txtRecherche);
        Personne6Theme.stylePrimaryButton(btnCharger);
        Personne6Theme.styleSecondaryButton(btnRechercher);
        Personne6Theme.styleAccentButton(btnImporter);
        Personne6Theme.stylePrimaryButton(btnModifier);
        Personne6Theme.styleDangerButton(btnSupprimer);
        Personne6Theme.styleSecondaryButton(btnOuvrir);

        // Filtre par type : "null" = tous les types
        DefaultComboBoxModel<TypeDocument> modelType = (DefaultComboBoxModel<TypeDocument>) cmbTypeFiltre.getModel();
        modelType.addElement(null);
        for (TypeDocument type : TypeDocument.values()) {
            modelType.addElement(type);
        }
        cmbTypeFiltre.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                return super.getListCellRendererComponent(
                        list, value == null ? "Tous les types" : value, index, isSelected, cellHasFocus);
            }
        });

        // Barre du haut : dossier + recherche
        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        barre.setBackground(Theme.surface());
        barre.setBorder(BorderFactory.createLineBorder(Theme.border()));
        barre.add(new JLabel("ID dossier médical :"));
        barre.add(txtIdDm);
        barre.add(btnCharger);
        barre.add(Box.createHorizontalStrut(16));
        barre.add(new JLabel("Mot-clé :"));
        barre.add(txtRecherche);
        barre.add(new JLabel("Type :"));
        barre.add(cmbTypeFiltre);
        barre.add(btnRechercher);

        // Tableau
        tableModel = new DefaultTableModel(new Object[]{"ID", "Titre", "Type", "Date d'ajout", "Fichier"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Personne6Theme.styleTable(table);

        JScrollPane tableScroll = new JScrollPane(table);
        Personne6Theme.styleScrollPane(tableScroll);

        // Aperçu
        lblApercu.setVerticalAlignment(SwingConstants.CENTER);
        lblApercu.setForeground(Theme.textMuted());
        JScrollPane apercuScroll = new JScrollPane(lblApercu);
        Personne6Theme.styleScrollPane(apercuScroll);
        apercuScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Theme.border()),
                "Aperçu"));
        apercuScroll.setPreferredSize(new Dimension(APERCU_MAX + 30, APERCU_MAX + 30));
        afficherApercu(null);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, apercuScroll);
        split.setResizeWeight(0.6);
        split.setBorder(null);

        // Boutons
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        boutons.setOpaque(false);
        boutons.add(btnOuvrir);
        boutons.add(btnSupprimer);
        boutons.add(btnModifier);
        boutons.add(btnImporter);

        add(barre, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
    }

    // ---------- Lecture des champs ----------

    public String getIdDmText() {
        return txtIdDm.getText().trim();
    }

    public String getRecherche() {
        return txtRecherche.getText().trim();
    }

    /** Type choisi dans le filtre, ou null pour « tous les types ». */
    public TypeDocument getTypeFiltre() {
        return (TypeDocument) cmbTypeFiltre.getSelectedItem();
    }

    public JButton getBtnCharger() { return btnCharger; }
    public JButton getBtnRechercher() { return btnRechercher; }
    public JButton getBtnImporter() { return btnImporter; }
    public JButton getBtnModifier() { return btnModifier; }
    public JButton getBtnSupprimer() { return btnSupprimer; }
    public JButton getBtnOuvrir() { return btnOuvrir; }
    public JTable getTable() { return table; }

    public void setIdDm(Long idDm) {
        txtIdDm.setText(idDm == null ? "" : String.valueOf(idDm));
    }

    // ---------- Affichage ----------

    public void afficherDocuments(List<DocumentMedical> documents) {
        tableModel.setRowCount(0);
        for (DocumentMedical d : documents) {
            var chemin = d.getCheminFichier();
            tableModel.addRow(new Object[]{
                    d.getId(),
                    d.getTitre(),
                    d.getType(),
                    d.getDateAjout() == null ? "" : d.getDateAjout().format(FORMAT_DATE),
                    chemin == null ? "" : chemin.substring(chemin.lastIndexOf('/') + 1)
            });
        }
    }

    /** Affiche l'image dans l'aperçu ; pour un PDF ou un fichier illisible, affiche un message. */
    public void afficherApercu(Path fichier) {
        if (fichier == null) {
            messageApercu("Sélectionnez un document pour voir l'aperçu");
            return;
        }
        var nom = fichier.getFileName().toString();
        var point = nom.lastIndexOf('.');
        var extension = point < 0 ? "" : nom.substring(point + 1).toLowerCase(Locale.ROOT);
        if (!EXTENSIONS_IMAGES.contains(extension)) {
            messageApercu("Aperçu indisponible pour ce type de fichier (utilisez « Ouvrir »)");
            return;
        }
        try {
            BufferedImage image = ImageIO.read(fichier.toFile());
            if (image == null) {
                messageApercu("Image illisible");
                return;
            }
            double echelle = Math.min(1.0, Math.min(
                    (double) APERCU_MAX / image.getWidth(), (double) APERCU_MAX / image.getHeight()));
            Image reduite = image.getScaledInstance(
                    Math.max(1, (int) (image.getWidth() * echelle)),
                    Math.max(1, (int) (image.getHeight() * echelle)),
                    Image.SCALE_SMOOTH);
            lblApercu.setText(null);
            lblApercu.setIcon(new ImageIcon(reduite));
        } catch (IOException e) {
            messageApercu("Fichier introuvable ou illisible");
        }
    }

    private void messageApercu(String message) {
        lblApercu.setIcon(null);
        lblApercu.setText(message);
    }

    // ---------- Dialogues ----------

    /**
     * Fenêtre d'import (avecFichier = true) ou de modification (false).
     *
     * @return les données saisies, ou null si l'utilisateur annule
     */
    public DocumentSaisie demanderSaisie(String titreDialogue, DocumentMedical initial, boolean avecFichier) {
        JTextField txtTitre = new JTextField(initial == null ? "" : initial.getTitre(), 25);
        JComboBox<TypeDocument> cmbType = new JComboBox<>(TypeDocument.values());
        if (initial != null) {
            cmbType.setSelectedItem(initial.getType());
        }
        JTextArea txtDescription = new JTextArea(initial == null || initial.getDescription() == null
                ? "" : initial.getDescription(), 4, 25);
        txtDescription.setLineWrap(true);

        JLabel lblFichier = new JLabel("(aucun fichier choisi)");
        Path[] choisi = new Path[1];
        JButton btnParcourir = new JButton("Parcourir...");
        btnParcourir.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                    "Images et PDF", "png", "jpg", "jpeg", "gif", "bmp", "pdf"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                choisi[0] = chooser.getSelectedFile().toPath();
                lblFichier.setText(choisi[0].getFileName().toString());
                if (txtTitre.getText().isBlank()) {
                    txtTitre.setText(lblFichier.getText().replaceFirst("\\.[^.]*$", ""));
                }
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        if (avecFichier) {
            form.add(btnParcourir);
            form.add(lblFichier);
        }
        form.add(new JLabel("Titre :"));
        form.add(txtTitre);
        form.add(new JLabel("Type :"));
        form.add(cmbType);
        form.add(new JLabel("Description :"));
        form.add(new JScrollPane(txtDescription));

        int reponse = JOptionPane.showConfirmDialog(
                this, form, titreDialogue, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (reponse != JOptionPane.OK_OPTION) {
            return null;
        }
        return new DocumentSaisie(
                choisi[0], txtTitre.getText().trim(), (TypeDocument) cmbType.getSelectedItem(),
                txtDescription.getText().trim());
    }

    public void ouvrirExterne(Path fichier) {
        try {
            if (!Desktop.isDesktopSupported()) {
                afficherErreur("L'ouverture de fichiers n'est pas supportée sur ce système.");
                return;
            }
            Desktop.getDesktop().open(fichier.toFile());
        } catch (Exception e) {
            afficherErreur("Impossible d'ouvrir le fichier : " + e.getMessage());
        }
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
}