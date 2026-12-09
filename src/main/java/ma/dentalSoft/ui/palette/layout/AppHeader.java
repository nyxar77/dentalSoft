package ma.dentalSoft.ui.palette.layout;

import java.awt.BorderLayout;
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

/** En-tête commun affichant l'identité visuelle DentalSoft et la session active. */
public final class AppHeader extends JPanel {

    public AppHeader(UserPrincipal principal, Consumer<String> menuAction) {
        super(new BorderLayout());
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(10, Theme.SPACE_MD, 10, Theme.SPACE_LG)));

        var brand = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        brand.setOpaque(false);
        var logo = new JLabel(Theme.logo(48));
        var names = new JPanel(new GridLayout(0, 1));
        names.setOpaque(false);
        var title = new JLabel("DentalSoft");
        title.setFont(Theme.font(Font.BOLD, 23));
        title.setForeground(Theme.PRIMARY);
        var subtitle = new JLabel("Cabinet dentaire • Espace de gestion");
        subtitle.setFont(Theme.font(Font.PLAIN, 12));
        subtitle.setForeground(Theme.TEXT_MUTED);
        names.add(title);
        names.add(subtitle);
        brand.add(logo);
        brand.add(names);

        var user = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        user.setOpaque(false);
        var identity = new JPanel(new GridLayout(0, 1));
        identity.setOpaque(false);
        var fullName = new JLabel(principal.nom(), JLabel.RIGHT);
        fullName.setFont(Theme.font(Font.BOLD, 15));
        fullName.setForeground(Theme.TEXT);

        var details = new ArrayList<String>();
        details.add(roleLabel(principal));
        if (principal.email() != null && !principal.email().isBlank()) {
            details.add(principal.email());
        }
        var roleLabel = new JLabel(String.join(" • ", details), JLabel.RIGHT);
        roleLabel.setFont(Theme.font(Font.PLAIN, 12));
        roleLabel.setForeground(Theme.TEXT_MUTED);
        identity.add(fullName);
        identity.add(roleLabel);

        var avatar = new JButton(Theme.avatar(principal.role(), 52));
        avatar.setToolTipText("Ouvrir le menu du compte");
        avatar.setBorder(BorderFactory.createEmptyBorder());
        avatar.setContentAreaFilled(false);
        avatar.setFocusPainted(false);
        user.add(identity);
        user.add(avatar);

        if (menuAction != null) {
            var popup = accountMenu(menuAction);
            avatar.addActionListener(event -> popup.show(avatar, 0, avatar.getHeight()));
        }

        add(brand, BorderLayout.WEST);
        add(user, BorderLayout.EAST);
    }

    private static JPopupMenu accountMenu(Consumer<String> action) {
        var popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        popup.setBackground(Theme.SURFACE);
        addMenuItem(popup, "Déconnexion", Theme.Symbol.LOGOUT, "LOGOUT", action);
        return popup;
    }

    private static void addMenuItem(
            JPopupMenu popup,
            String text,
            Theme.Symbol symbol,
            String command,
            Consumer<String> action) {
        var item = new JMenuItem(text, Theme.symbol(symbol, 18, Theme.PRIMARY));
        item.setFont(Theme.font(Font.BOLD, 14));
        item.setForeground(Theme.TEXT);
        item.setBackground(Theme.SURFACE);
        item.setIconTextGap(Theme.SPACE_SM);
        item.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 28));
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
