package ma.dentalSoft.ui.palette.components;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Panneau arrondi anti-aliasé pour les cartes et conteneurs modernes. */
public class RoundedPanel extends JPanel {

    private final int arc;
    private Color fillColor;
    private Color strokeColor;

    public RoundedPanel(LayoutManager layout, int arc, Color fillColor, Color strokeColor) {
        super(layout);
        this.arc = arc;
        this.fillColor = fillColor;
        this.strokeColor = strokeColor;
        setOpaque(false);
    }

    public void setCardColors(Color fillColor, Color strokeColor) {
        this.fillColor = fillColor;
        this.strokeColor = strokeColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (fillColor != null) {
                g2.setColor(fillColor);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            if (strokeColor != null) {
                g2.setColor(strokeColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
