package ma.dentalSoft.ui.palette.layout;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import ma.dentalSoft.ui.palette.Theme;

/** Pied de page commun : état technique, version et horloge. */
public final class AppFooter extends JPanel {

    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm");
    private final JLabel clock = new JLabel();
    private final Timer timer;

    public AppFooter() {
        super(new BorderLayout());
        setBackground(Theme.surface());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.border()),
                BorderFactory.createEmptyBorder(8, Theme.SPACE_MD, 8, Theme.SPACE_MD)));

        var status = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        status.setOpaque(false);
        var connected = new JLabel(
                "Base de données opérationnelle",
                Theme.symbol(Theme.Symbol.DATABASE, 13, Theme.SUCCESS),
                JLabel.LEFT);
        connected.setForeground(Theme.textMuted());
        connected.setFont(Theme.font(Font.PLAIN, 12));
        status.add(connected);

        var version = new JLabel("•  DentalSoft 1.0  •  Thème " + (Theme.isDark() ? "Sombre" : "Clair"));
        version.setFont(Theme.font(Font.PLAIN, 12));
        version.setForeground(Theme.textMuted());
        status.add(version);
        add(status, BorderLayout.WEST);

        clock.setIcon(Theme.symbol(Theme.Symbol.CLOCK, 14, Theme.primary()));
        clock.setFont(Theme.font(Font.PLAIN, 12));
        clock.setForeground(Theme.textMuted());
        add(clock, BorderLayout.EAST);

        updateClock();
        timer = new Timer(30_000, event -> updateClock());
        timer.start();
    }

    public void stopClock() {
        timer.stop();
    }

    private void updateClock() {
        clock.setText("  " + LocalDateTime.now().format(CLOCK_FORMAT));
    }
}
