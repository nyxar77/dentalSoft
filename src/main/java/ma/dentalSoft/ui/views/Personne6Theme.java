
package ma.dentalSoft.ui.views;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

public final class Personne6Theme {

    public static final Color BACKGROUND = new Color(11, 18, 35);
    public static final Color SIDEBAR = new Color(8, 13, 27);
    public static final Color PANEL = new Color(21, 31, 52);
    public static final Color PANEL_LIGHT = new Color(28, 42, 66);
    public static final Color BORDER = new Color(42, 58, 84);

    public static final Color CYAN = new Color(42, 190, 245);
    public static final Color TURQUOISE = new Color(38, 210, 190);

    public static final Color TEXT = new Color(235, 241, 250);
    public static final Color MUTED = new Color(145, 160, 181);

    private Personne6Theme() {
    }

    public static void stylePanel(JPanel panel) {
        panel.setBackground(BACKGROUND);
        panel.setForeground(TEXT);
    }

    public static void styleCard(JPanel panel) {
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));
    }

    public static void styleLabel(JLabel label) {
        label.setForeground(TEXT);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
    }

    public static void styleTitle(JLabel label) {
        label.setForeground(TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 22));
    }

    public static void styleField(JTextField field) {
        field.setBackground(PANEL_LIGHT);
        field.setForeground(TEXT);
        field.setCaretColor(CYAN);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(9, 10, 9, 10)
        ));
    }

    public static void styleButton(JButton button, Color color) {
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
    }

    public static void styleTable(JTable table) {
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setGridColor(BORDER);
        table.setSelectionBackground(new Color(32, 91, 112));
        table.setSelectionForeground(Color.WHITE);
        table.setRowHeight(34);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setShowVerticalLines(false);

        table.getTableHeader().setBackground(PANEL_LIGHT);
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setFont(
                new Font("Segoe UI", Font.BOLD, 12)
        );
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        );
    }
}
