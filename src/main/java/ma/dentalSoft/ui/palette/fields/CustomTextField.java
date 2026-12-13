package ma.dentalSoft.ui.palette.fields;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Champ texte arrondi avec texte d'indication (placeholder). */
public class CustomTextField extends JTextField {

    private String hint;
    private int arcWidth = 20;
    private int arcHeight = 20;
    private Color borderColor = new Color(100, 150, 255);
    private Color backgroundColor = new Color(240, 240, 240);
    private Color gainColor = new Color(7, 28, 73);
    private Color lostColor = Color.GRAY;
    private Font gainFont;
    private Font lostFont;

    public CustomTextField(String hint) {
        this.hint = hint == null ? "" : hint;
        setOpaque(false);
        setBorder(new EmptyBorder(5, 16, 5, 16));
        lostFont = new Font(Font.SANS_SERIF, Font.ITALIC, 15);
        gainFont = lostFont.deriveFont(Font.BOLD, 17f);
        setForeground(gainColor);
        setFont(gainFont);
        setHorizontalAlignment(JTextField.LEFT);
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

            if (getText().isEmpty() && !hint.isEmpty()) {
                g2.setColor(lostColor);
                g2.setFont(lostFont);
                g2.drawString(
                        hint,
                        getInsets().left,
                        getHeight() / 2 + g2.getFontMetrics().getAscent() / 2 - 2);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    public String getHint() {
        return hint;
    }

    public void setHint(String hint) {
        this.hint = hint == null ? "" : hint;
        repaint();
    }

    public void setArcWeight(int arcWeight) {
        this.arcWidth = arcWeight;
        this.arcHeight = arcWeight;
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

    public void setGainColor(Color gainColor) {
        this.gainColor = gainColor;
        setForeground(gainColor);
        repaint();
    }
}
