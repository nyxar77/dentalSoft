package ma.dentalSoft.ui.views;

import ma.dentalSoft.domain.EtatDent;
import ma.dentalSoft.domain.StatutDent;
import ma.dentalSoft.ui.palette.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Odontogramme interactif (32 dents, numérotation FDI).
 * Destiné à InterfaceMedecin. Cliquer sur une dent permet de changer son état.
 */
public class OdontogrammePanel extends JPanel {

    /** Données saisies dans la fenêtre de modification d'une dent. */
    public record EtatSaisie(StatutDent statut, String remarque) {
    }

    private static final Map<StatutDent, Color> COULEURS = new EnumMap<>(StatutDent.class);

    static {
        COULEURS.put(StatutDent.SAINE, new Color(200, 230, 201));
        COULEURS.put(StatutDent.CARIEE, new Color(239, 154, 154));
        COULEURS.put(StatutDent.TRAITEE, new Color(144, 202, 249));
        COULEURS.put(StatutDent.ABSENTE, new Color(224, 224, 224));
        COULEURS.put(StatutDent.COURONNEE, new Color(255, 224, 130));
        COULEURS.put(StatutDent.IMPLANT, new Color(206, 147, 216));
    }

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JTextField txtIdDm = new JTextField(8);
    private final JButton btnCharger = new JButton("Charger");
    private final JLabel lblResume = new JLabel(" ");
    private final Map<Integer, DentComponent> dents = new LinkedHashMap<>();

    private Consumer<Integer> dentListener = numDent -> { };

    public OdontogrammePanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.background());
        setBorder(new EmptyBorder(16, 18, 16, 18));

        Personne6Theme.styleField(txtIdDm);
        Personne6Theme.stylePrimaryButton(btnCharger);
        lblResume.setFont(Theme.font(Font.BOLD, 13));
        lblResume.setForeground(Theme.textMuted());

        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        barre.setBackground(Theme.surface());
        barre.setBorder(BorderFactory.createLineBorder(Theme.border()));
        barre.add(new JLabel("ID dossier médical :"));
        barre.add(txtIdDm);
        barre.add(btnCharger);
        barre.add(Box.createHorizontalStrut(16));
        barre.add(lblResume);

        JPanel schema = new JPanel(new GridLayout(2, 1, 0, 28));
        schema.setBackground(Theme.surface());
        schema.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.border()),
                new EmptyBorder(24, 16, 24, 16)
        ));
        schema.add(creerRangee(new int[]{18, 17, 16, 15, 14, 13, 12, 11}, new int[]{21, 22, 23, 24, 25, 26, 27, 28}));
        schema.add(creerRangee(new int[]{48, 47, 46, 45, 44, 43, 42, 41}, new int[]{31, 32, 33, 34, 35, 36, 37, 38}));

        add(barre, BorderLayout.NORTH);
        add(schema, BorderLayout.CENTER);
        add(creerLegende(), BorderLayout.SOUTH);
    }

    private JPanel creerRangee(int[] gauche, int[] droite) {
        JPanel rangee = new JPanel(new GridLayout(1, 17, 4, 4));
        rangee.setOpaque(false);
        for (int numDent : gauche) {
            rangee.add(creerDent(numDent));
        }
        JPanel sep = new JPanel();
        sep.setOpaque(false);
        rangee.add(sep); // séparation entre les deux côtés (ligne médiane)
        for (int numDent : droite) {
            rangee.add(creerDent(numDent));
        }
        return rangee;
    }

    private DentComponent creerDent(int numDent) {
        DentComponent dent = new DentComponent(numDent);
        dent.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                dentListener.accept(numDent);
            }
        });
        dents.put(numDent, dent);
        return dent;
    }

    private JPanel creerLegende() {
        JPanel legende = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 8));
        legende.setBackground(Theme.surface());
        legende.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Theme.border()),
                "Légende"));
        for (StatutDent statut : StatutDent.values()) {
            JLabel pastille = new JLabel("  " + statut.name() + "  ");
            pastille.setOpaque(true);
            pastille.setBackground(COULEURS.get(statut));
            pastille.setForeground(new Color(15, 23, 42));
            pastille.setFont(Theme.font(Font.BOLD, 12));
            pastille.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.border()),
                    new EmptyBorder(4, 8, 4, 8)
            ));
            legende.add(pastille);
        }
        return legende;
    }

    // ---------- Accès (pour le contrôleur) ----------

    public String getIdDmText() {
        return txtIdDm.getText().trim();
    }

    public JButton getBtnCharger() {
        return btnCharger;
    }

    public void setIdDm(Long idDm) {
        txtIdDm.setText(idDm == null ? "" : String.valueOf(idDm));
    }

    /** Appelé avec le numéro FDI de la dent sur laquelle l'utilisateur clique. */
    public void setDentListener(Consumer<Integer> dentListener) {
        this.dentListener = dentListener;
    }

    // ---------- Affichage ----------

    public void afficherOdontogramme(List<EtatDent> etats) {
        int cariees = 0;
        int absentes = 0;
        int traitees = 0;
        for (EtatDent etat : etats) {
            DentComponent dent = dents.get(etat.getNumDent());
            if (dent != null) {
                dent.setEtat(etat);
            }
            switch (etat.getStatut()) {
                case CARIEE -> cariees++;
                case ABSENTE -> absentes++;
                case TRAITEE -> traitees++;
                default -> { }
            }
        }
        lblResume.setText("Cariées : " + cariees + "   Traitées : " + traitees + "   Absentes : " + absentes);
        repaint();
    }

    /**
     * Fenêtre de modification de l'état d'une dent.
     *
     * @return le nouvel état saisi, ou null si l'utilisateur annule
     */
    public EtatSaisie demanderEtat(EtatDent courant) {
        JComboBox<StatutDent> cmbStatut = new JComboBox<>(StatutDent.values());
        cmbStatut.setSelectedItem(courant.getStatut());
        JTextArea txtRemarque = new JTextArea(courant.getRemarque() == null ? "" : courant.getRemarque(), 4, 25);
        txtRemarque.setLineWrap(true);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Statut :"));
        form.add(cmbStatut);
        form.add(new JLabel("Remarque clinique :"));
        form.add(new JScrollPane(txtRemarque));

        int reponse = JOptionPane.showConfirmDialog(
                this, form, "Dent " + courant.getNumDent(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (reponse != JOptionPane.OK_OPTION) {
            return null;
        }
        return new EtatSaisie((StatutDent) cmbStatut.getSelectedItem(), txtRemarque.getText().trim());
    }

    public void afficherMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    /** Une dent dessinée à la main (couleur selon le statut), fiable quel que soit le Look & Feel. */
    private static final class DentComponent extends JComponent {

        private final int numDent;
        private EtatDent etat;

        private DentComponent(int numDent) {
            this.numDent = numDent;
            setPreferredSize(new Dimension(46, 64));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Dent " + numDent);
        }

        private void setEtat(EtatDent etat) {
            this.etat = etat;
            var texte = "Dent " + numDent + " : " + etat.getStatut();
            if (etat.getRemarque() != null) {
                texte += " - " + etat.getRemarque();
            }
            if (etat.getDateMaj() != null) {
                texte += " (maj " + etat.getDateMaj().format(FORMAT_DATE) + ")";
            }
            setToolTipText(texte);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            StatutDent statut = etat == null ? StatutDent.SAINE : etat.getStatut();
            int largeur = getWidth() - 2;
            int hauteur = getHeight() - 2;

            g2.setColor(COULEURS.get(statut));
            g2.fillRoundRect(1, 1, largeur, hauteur, 14, 14);
            g2.setColor(Color.DARK_GRAY);
            g2.drawRoundRect(1, 1, largeur, hauteur, 14, 14);

            if (statut == StatutDent.ABSENTE) {
                g2.drawLine(8, 8, largeur - 6, hauteur - 6);
                g2.drawLine(largeur - 6, 8, 8, hauteur - 6);
            }

            g2.setColor(Color.BLACK);
            g2.setFont(getFont().deriveFont(Font.BOLD, 13f));
            String texte = String.valueOf(numDent);
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(texte, (getWidth() - metrics.stringWidth(texte)) / 2,
                    (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
            g2.dispose();
        }
    }
}