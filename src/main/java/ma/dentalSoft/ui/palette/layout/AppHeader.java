package ma.dentalSoft.ui.palette.layout;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.ui.palette.Theme;

/** En-tête commun affichant l'identité DentalSoft, le sélecteur de thème et la session active. */
public final class AppHeader extends JPanel {

    public AppHeader(UserPrincipal principal, Consumer<String> menuAction) {
        super(new BorderLayout());
        setBackground(Theme.surface());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.border()),
                BorderFactory.createEmptyBorder(10, Theme.SPACE_MD, 10, Theme.SPACE_LG)));

        var brand = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        brand.setOpaque(false);
        var logo = new JLabel(Theme.logo(42));
        var names = new JPanel(new GridLayout(0, 1));
        names.setOpaque(false);
        var title = new JLabel("DentalSoft");
        title.setFont(Theme.font(Font.BOLD, 21));
        title.setForeground(Theme.primary());
        var subtitle = new JLabel("Cabinet dentaire • Gestion intégrée");
        subtitle.setFont(Theme.font(Font.PLAIN, 12));
        subtitle.setForeground(Theme.textMuted());
        names.add(title);
        names.add(subtitle);
        brand.add(logo);
        brand.add(names);

        var rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_MD, 0));
        rightBar.setOpaque(false);

        if (menuAction != null) {
            String themeLabel = Theme.isDark() ? "Mode Clair" : "Mode Sombre";
            var themeBtn = Theme.actionButton(themeLabel, Theme.Symbol.LOGO, false);
            themeBtn.setToolTipText("Basculer entre le thème clair et le thème sombre");
            themeBtn.addActionListener(e -> menuAction.accept("TOGGLE_THEME"));
            rightBar.add(themeBtn);
        }

        var identity = new JPanel(new GridLayout(0, 1));
        identity.setOpaque(false);
        var fullName = new JLabel(principal.nom(), JLabel.RIGHT);
        fullName.setFont(Theme.font(Font.BOLD, 14));
        fullName.setForeground(Theme.text());

        var details = new ArrayList<String>();
        details.add(roleLabel(principal));
        if (principal.email() != null && !principal.email().isBlank()) {
            details.add(principal.email());
        }
        var roleLabel = new JLabel(String.join(" • ", details), JLabel.RIGHT);
        roleLabel.setFont(Theme.font(Font.PLAIN, 12));
        roleLabel.setForeground(Theme.textMuted());
        identity.add(fullName);
        identity.add(roleLabel);

        var avatar = new JButton(Theme.avatar(principal.role(), 46));
        avatar.setToolTipText("Ouvrir le menu du compte");
        avatar.setBorder(BorderFactory.createEmptyBorder());
        avatar.setContentAreaFilled(false);
        avatar.setFocusPainted(false);
        avatar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        rightBar.add(identity);
        rightBar.add(avatar);

        if (menuAction != null) {
            var popup = accountMenu(menuAction);
            avatar.addActionListener(event -> popup.show(avatar, avatar.getWidth() - popup.getPreferredSize().width, avatar.getHeight() + 6));
        }

        add(brand, BorderLayout.WEST);
        add(rightBar, BorderLayout.EAST);
    }

    private static JPopupMenu accountMenu(Consumer<String> action) {
        var popup = new JPopupMenu();
        popup.setOpaque(true);
        popup.setBackground(Theme.surface());
        popup.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.border(), 1),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));

        addMenuItem(
                popup,
                Theme.isDark() ? "Passer en Mode Clair" : "Passer en Mode Sombre",
                Theme.Symbol.LOGO,
                "TOGGLE_THEME",
                Theme.text(),
                action);
        popup.addSeparator();
        addMenuItem(popup, "Déconnexion", Theme.Symbol.LOGOUT, "LOGOUT", Theme.ERROR, action);
        return popup;
    }

    private static void addMenuItem(
            JPopupMenu popup,
            String text,
            Theme.Symbol symbol,
            String command,
            java.awt.Color fg,
            Consumer<String> action) {
        var item = new JMenuItem(text, Theme.symbol(symbol, 17, fg));
        item.setOpaque(true);
        item.setFont(Theme.font(Font.BOLD, 13));
        item.setForeground(fg);
        item.setBackground(Theme.surface());
        item.setIconTextGap(10);
        item.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 20));
        item.addActionListener(event -> action.accept(command));
        popup.add(item);
    }

    private static String roleLabel(UserPrincipal principal) {
        if (principal.role() == null) {
            return "Utilisateur";
        }
        return switch (principal.role()) {
            case MEDECIN -> principal.specialite() != null && !principal.specialite().isBlank()
                    ? "Médecin (" + principal.specialite() + ")"
                    : "Médecin";
            case SECRETAIRE -> "Secrétaire";
            case ADMIN -> "Administrateur";
        };
    }
}
