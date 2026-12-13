package ma.dentalSoft.ui.palette.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import ma.dentalSoft.ui.palette.Theme;

/**
 * Bouton arrondi entièrement peint en Java2D afin d'assurer un rendu uniforme,
 * contrasté et fluide en mode Clair et Sombre sous Linux/Wayland, macOS et Windows.
 */
public class ModernButton extends JButton {

    private final Color baseBg;
    private final Color hoverBg;
    private final Color strokeColor;
    private final int arc;
    private boolean hovered;

    public ModernButton(
            String text,
            Icon icon,
            Color baseBg,
            Color hoverBg,
            Color foreground,
            Color strokeColor,
            int arc) {
        super(text, icon);
        this.baseBg = baseBg;
        this.hoverBg = hoverBg;
        this.strokeColor = strokeColor;
        this.arc = arc;

        setFont(Theme.font(Font.BOLD, 14));
        setForeground(foreground);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setIconTextGap(8);
        setBorder(new EmptyBorder(10, 16, 10, 16));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = hovered ? hoverBg : baseBg;
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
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
