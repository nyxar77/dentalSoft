package ma.dentalSoft.ui.palette.fields;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Champ mot de passe arrondi avec texte d'indication (placeholder). */
public class CustomPasswordField extends JPasswordField {

    private String hint;
    private int arcWidth = 20;
    private int arcHeight = 20;
    private Color borderColor = new Color(100, 150, 255);
    private Color backgroundColor = new Color(240, 240, 240);
    private Font lostFont;
    private Font gainFont;
    private Color gainColor = new Color(7, 28, 73);
    private Color lostColor = Color.GRAY;

    public CustomPasswordField(String hint) {
        this.hint = hint == null ? "" : hint;
        lostFont = new Font(Font.SANS_SERIF, Font.ITALIC, 15);
        gainFont = lostFont.deriveFont(Font.BOLD, 17f);
        setOpaque(false);
        setBorder(new EmptyBorder(5, 16, 5, 16));
        setHorizontalAlignment(JTextField.LEFT);
    }

    public CustomPasswordField() {
        this("Mot de passe");
    }

    public void setGainColor(Color gainColor) {
        this.gainColor = gainColor;
        setForeground(gainColor);
        repaint();
    }

    public void setLostColor(Color lostColor) {
        this.lostColor = lostColor;
        repaint();
    }

    public void setLostFont(Font lostFont) {
        this.lostFont = lostFont;
        repaint();
    }

    public void setGainFont(Font gainFont) {
        this.gainFont = gainFont;
        setFont(gainFont);
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setBackgroundColor(Color backgroundColor) {
        this.backgroundColor = backgroundColor;
        repaint();
    }

    public void setHint(String hint) {
        this.hint = hint == null ? "" : hint;
        repaint();
    }

    public void setArc(int arcWidth, int arcHeight) {
        this.arcWidth = arcWidth;
        this.arcHeight = arcHeight;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arcWidth, arcHeight);
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arcWidth, arcHeight);

            if (getPassword().length == 0 && !isFocusOwner() && !hint.isEmpty()) {
                g2.setFont(lostFont);
                g2.setColor(lostColor);
                FontMetrics fm = g2.getFontMetrics();
                int x = getInsets().left;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(hint, x, y);
            } else {
                super.paintComponent(g);
            }
        } finally {
            g2.dispose();
        }
    }
}
