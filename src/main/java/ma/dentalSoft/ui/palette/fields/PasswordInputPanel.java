package ma.dentalSoft.ui.palette.fields;

import java.awt.Cursor;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import ma.dentalSoft.ui.palette.Theme;

/** Champ mot de passe thématisé avec bouton afficher/masquer intégré. */
public final class PasswordInputPanel extends JPanel {

    private final CustomPasswordField field;

    public PasswordInputPanel(String hint) {
        setLayout(null);
        setOpaque(false);
        setPreferredSize(new Dimension(340, Theme.FIELD_HEIGHT));
        setMinimumSize(new Dimension(220, Theme.FIELD_HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.FIELD_HEIGHT));

        field = new CustomPasswordField(hint);
        Theme.style(field);
        field.setBorder(BorderFactory.createEmptyBorder(5, 14, 5, 50));
        field.setHorizontalAlignment(CustomPasswordField.LEFT);

        var visible = new JToggleButton(Theme.symbol(Theme.Symbol.DETAILS, 17, Theme.textMuted()));
        visible.setToolTipText("Afficher ou masquer le mot de passe");
        visible.setOpaque(false);
        visible.setContentAreaFilled(false);
        visible.setBorderPainted(false);
        visible.setFocusPainted(false);
        visible.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        char defaultEcho = field.getEchoChar();
        visible.addActionListener(event -> {
            boolean show = visible.isSelected();
            field.setEchoChar(show ? (char) 0 : defaultEcho);
            visible.setToolTipText(show ? "Masquer le mot de passe" : "Afficher le mot de passe");
        });

        add(visible);
        add(field);
        setComponentZOrder(visible, 0);
    }

    @Override
    public void doLayout() {
        int width = getWidth();
        int height = getHeight();
        field.setBounds(0, 0, width, height);
        var eye = getComponent(0);
        int buttonSize = 38;
        eye.setBounds(
                Math.max(0, width - buttonSize - 6),
                Math.max(0, (height - buttonSize) / 2),
                buttonSize,
                buttonSize);
    }

    public char[] getPassword() {
        return field.getPassword();
    }

    public CustomPasswordField getField() {
        return field;
    }
}
