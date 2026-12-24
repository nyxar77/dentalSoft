package ma.dentalSoft.ui.panels;

import java.awt.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Utilitaires partagés par les panneaux du module Consultations / Actes :
 * dialogues, parsing des champs de saisie, rendu monétaire et gestion uniforme des erreurs.
 */
final class PanelSupport {

    private PanelSupport() {
    }

    /** Message lisible à afficher pour une exception remontée par un service. */
    static String messageOf(RuntimeException ex) {
        if (ex instanceof ServiceException || ex instanceof IllegalArgumentException) {
            return ex.getMessage();
        }
        if (ex instanceof RepositoryException) {
            return "Erreur d'accès aux données : " + ex.getMessage();
        }
        return "Erreur inattendue : " + ex.getMessage();
    }

    static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    static void showWarning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.WARNING_MESSAGE);
    }

    static boolean confirm(Component parent, String message, String title) {
        Object[] options = {"Oui", "Non"};
        int choice = JOptionPane.showOptionDialog(
                parent, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[1]);
        return choice == 0;
    }

    static String formatMoney(BigDecimal value) {
        BigDecimal v = value == null ? BigDecimal.ZERO : value;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString() + " MAD";
    }

    static Long parseLongRequired(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du " + label + " est obligatoire");
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("L'identifiant du " + label + " est invalide");
        }
    }

    static Long parseLongOptional(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static Integer parseIntegerOptional(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Le champ « " + label + " » est invalide");
        }
    }

    static BigDecimal parseDecimalRequired(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Le champ « " + label + " » est obligatoire");
        }
        return parseDecimal(raw, label);
    }

    static BigDecimal parseDecimalOptional(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return parseDecimal(raw, label);
    }

    private static BigDecimal parseDecimal(String raw, String label) {
        try {
            return new BigDecimal(raw.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Le champ « " + label + " » est invalide");
        }
    }

    /** Aligne à droite et formate les colonnes BigDecimal (montants). */
    static void installMoneyRenderer(JTable table) {
        table.setDefaultRenderer(BigDecimal.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected, boolean focus, int row, int col) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        t, value, selected, focus, row, col);
                label.setHorizontalAlignment(SwingConstants.RIGHT);
                label.setText(value instanceof BigDecimal bd
                        ? bd.setScale(2, RoundingMode.HALF_UP).toPlainString()
                        : "");
                return label;
            }
        });
    }
}
