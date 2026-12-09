package ma.dentalSoft.ui.palette.layout;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import ma.dentalSoft.ui.palette.Theme;

/** Navigation principale latérale commune aux modules DentalSoft. */
public final class AppSidebar extends JPanel {

    public record NavItem(String id, String label, Theme.Symbol symbol) { }

    private final Map<String, JButton> buttons = new LinkedHashMap<>();

    public AppSidebar(List<NavItem> items, Consumer<String> navigation) {
        super(new BorderLayout());
        setBackground(Theme.SIDEBAR);
        setPreferredSize(new Dimension(225, 0));
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_SM, Theme.SPACE_MD, Theme.SPACE_SM));

        var caption = new JLabel("  Navigation");
        caption.setFont(Theme.font(Font.BOLD, 12));
        caption.setForeground(Theme.SIDEBAR_TEXT_MUTED);
        add(caption, BorderLayout.NORTH);

        var menu = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM));
        menu.setOpaque(false);
        menu.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_MD, 0, 0, 0));

        for (NavItem item : items) {
            addItem(menu, item, navigation);
        }

        var holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(menu, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);

        if (!items.isEmpty()) {
            select(items.get(0).id());
        }
    }

    public void select(String page) {
        buttons.forEach((name, button) -> {
            boolean active = name.equals(page);
            button.setBackground(active ? Theme.ACCENT : Theme.SIDEBAR);
            button.setForeground(Theme.SIDEBAR_TEXT);
        });
    }

    private void addItem(JPanel menu, NavItem item, Consumer<String> navigation) {
        var button = new JButton(item.label(), Theme.symbol(item.symbol(), 20, Theme.SIDEBAR_TEXT));
        button.setHorizontalAlignment(JButton.LEFT);
        button.setIconTextGap(Theme.SPACE_SM);
        button.setFont(Theme.font(Font.BOLD, 15));
        button.setForeground(Theme.SIDEBAR_TEXT);
        button.setBackground(Theme.SIDEBAR);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(13, 15, 13, 15));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                if (!button.getBackground().equals(Theme.ACCENT)) {
                    button.setBackground(Theme.SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent event) {
                if (!button.getBackground().equals(Theme.ACCENT)) {
                    button.setBackground(Theme.SIDEBAR);
                }
            }
        });
        button.addActionListener(event -> {
            select(item.id());
            navigation.accept(item.id());
        });
        buttons.put(item.id(), button);
        menu.add(button);
    }
}
