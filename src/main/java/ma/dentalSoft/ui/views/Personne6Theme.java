package ma.dentalSoft.ui.views;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import ma.dentalSoft.ui.palette.Theme;

/**
 * Pont de style unifié vers {@link Theme} (modes Clair &amp; Sombre dynamiques)
 * pour les vues Médicaments, Ordonnances, Prescriptions et Certificats.
 */
public final class Personne6Theme {

    private Personne6Theme() {
    }

    public static Color background() { return Theme.background(); }
    public static Color panel() { return Theme.surface(); }
    public static Color panelLight() { return Theme.surfaceAlt(); }
    public static Color border() { return Theme.border(); }
    public static Color primary() { return Theme.primary(); }
    public static Color accent() { return Theme.accent(); }
    public static Color text() { return Theme.text(); }
    public static Color muted() { return Theme.textMuted(); }

    public static void stylePanel(JPanel panel) {
        panel.setBackground(Theme.background());
        panel.setForeground(Theme.text());
    }

    public static void styleCard(JPanel panel) {
        panel.setBackground(Theme.surface());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.border()),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)
        ));
    }

    public static void styleLabel(JLabel label) {
        label.setForeground(Theme.text());
        label.setFont(Theme.font(Font.BOLD, 13));
    }

    public static void styleTitle(JLabel label) {
        label.setForeground(Theme.text());
        label.setFont(Theme.font(Font.BOLD, 22));
    }

    public static void styleSubtitle(JLabel label) {
        label.setForeground(Theme.textMuted());
        label.setFont(Theme.font(Font.PLAIN, 13));
    }

    public static void styleSectionTitle(JLabel label) {
        label.setForeground(Theme.text());
        label.setFont(Theme.font(Font.BOLD, 16));
    }

    public static void styleField(JTextField field) {
        field.setBackground(Theme.fieldBackground());
        field.setForeground(Theme.text());
        field.setCaretColor(Theme.text());
        field.setFont(Theme.font(Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.border()),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
    }

    public static void styleTextArea(JTextArea area) {
        area.setBackground(Theme.fieldBackground());
        area.setForeground(Theme.text());
        area.setCaretColor(Theme.text());
        area.setFont(Theme.font(Font.PLAIN, 14));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    }

    public static void stylePrimaryButton(JButton button) {
        styleButton(button, Theme.primary(), Theme.primaryText());
    }

    public static void styleAccentButton(JButton button) {
        styleButton(button, Theme.accent(), Color.WHITE);
    }

    public static void styleDangerButton(JButton button) {
        styleButton(button, Theme.ERROR, Color.WHITE);
    }

    public static void styleSecondaryButton(JButton button) {
        button.setBackground(Theme.surfaceAlt());
        button.setForeground(Theme.text());
        button.setFont(Theme.font(Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.border()),
                BorderFactory.createEmptyBorder(9, 18, 9, 18)
        ));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
    }

    public static void styleButton(JButton button, Color backgroundColor) {
        styleButton(button, backgroundColor, Color.WHITE);
    }

    private static void styleButton(JButton button, Color backgroundColor, Color foregroundColor) {
        button.setBackground(backgroundColor);
        button.setForeground(foregroundColor);
        button.setFont(Theme.font(Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);
    }

    public static void styleTable(JTable table) {
        table.setBackground(Theme.surface());
        table.setForeground(Theme.text());
        table.setGridColor(Theme.border());
        table.setSelectionBackground(Theme.accentSoft());
        table.setSelectionForeground(Theme.text());
        table.setRowHeight(36);
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);

        table.getTableHeader().setBackground(Theme.surfaceAlt());
        table.getTableHeader().setForeground(Theme.textMuted());
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12));
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));

        var renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                var comp = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column);
                comp.setBorder(new EmptyBorder(0, 12, 0, 12));
                if (!isSelected) {
                    comp.setBackground(row % 2 == 0 ? Theme.surface() : Theme.surfaceAlt());
                    comp.setForeground(Theme.text());
                }
                return comp;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    public static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.border()));
        scrollPane.setBackground(Theme.surface());
        scrollPane.getViewport().setBackground(Theme.surface());
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.border()),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        );
    }
}
