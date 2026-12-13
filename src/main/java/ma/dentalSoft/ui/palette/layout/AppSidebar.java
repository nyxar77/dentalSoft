package ma.dentalSoft.ui.palette.layout;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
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

/** Navigation latérale moderne à boutons pilules arrondis. */
public final class AppSidebar extends JPanel {

    public record NavItem(String id, String label, Theme.Symbol symbol) { }

    private final Map<String, SidebarButton> buttons = new LinkedHashMap<>();

    public AppSidebar(List<NavItem> items, Consumer<String> navigation) {
        super(new BorderLayout());
        setBackground(Theme.sidebar());
        setPreferredSize(new Dimension(235, 0));
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_SM, Theme.SPACE_MD, Theme.SPACE_SM));

        var caption = new JLabel("  NAVIGATION");
        caption.setFont(Theme.font(Font.BOLD, 11));
        caption.setForeground(Theme.sidebarTextMuted());
        add(caption, BorderLayout.NORTH);

        var menu = new JPanel(new GridLayout(0, 1, 0, 8));
        menu.setOpaque(false);
        menu.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_SM, 0, 0, 0));

        for (NavItem item : items) {
            var btn = new SidebarButton(item.label(), item.symbol());
            btn.addActionListener(event -> {
                select(item.id());
                navigation.accept(item.id());
            });
            buttons.put(item.id(), btn);
            menu.add(btn);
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
        buttons.forEach((name, button) -> button.setActive(name.equals(page)));
    }

    private static final class SidebarButton extends JButton {
        private final Theme.Symbol symbol;
        private boolean active;
        private boolean hovered;

        private SidebarButton(String label, Theme.Symbol symbol) {
            super(label);
            this.symbol = symbol;
            setHorizontalAlignment(JButton.LEFT);
            setIconTextGap(12);
            setFont(Theme.font(Font.BOLD, 14));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            updateIconAndText();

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

        private void setActive(boolean active) {
            this.active = active;
            updateIconAndText();
            repaint();
        }

        private void updateIconAndText() {
            Color fg = active ? Color.WHITE : Theme.sidebarTextMuted();
            setForeground(fg);
            setIcon(Theme.symbol(symbol, 19, fg));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (active) {
                    g2.setColor(Theme.accent());
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } else if (hovered) {
                    g2.setColor(Theme.sidebarHover());
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
