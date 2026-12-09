package ma.dentalSoft.ui.views;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.service.api.UserService;
import ma.dentalSoft.ui.controllers.MedicamentController;
import ma.dentalSoft.ui.palette.Theme;
import ma.dentalSoft.ui.palette.layout.AppFooter;
import ma.dentalSoft.ui.palette.layout.AppHeader;
import ma.dentalSoft.ui.palette.layout.AppSidebar;

/**
 * Fenêtre principale DentalSoft regroupant la barre latérale, l'en-tête de session
 * et l'accès unifié aux modules selon le rôle connecté.
 */
public class DentalSoftWorkspaceFrame extends JFrame {

    private final transient UserPrincipal principal;
    private final transient Runnable onLogout;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final AppFooter footer;

    public DentalSoftWorkspaceFrame(UserPrincipal principal, Runnable onLogout) {
        this.principal = principal;
        this.onLogout = onLogout;
        Theme.install();

        setTitle("DentalSoft — Espace " + roleTitle(principal.role()));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1240, 760);
        setMinimumSize(new java.awt.Dimension(980, 620));
        setLocationRelativeTo(null);

        var root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);

        var header = new AppHeader(principal, this::handleHeaderAction);
        var navItems = buildNavigationItems(principal.role());
        var sidebar = new AppSidebar(navItems, this::showPage);
        footer = new AppFooter();

        contentPanel.setBackground(Theme.BACKGROUND);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));

        registerModulePanels();

        root.add(header, BorderLayout.NORTH);
        root.add(sidebar, BorderLayout.WEST);
        root.add(contentPanel, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        showPage("DASHBOARD");
    }

    @Override
    public void dispose() {
        footer.stopClock();
        super.dispose();
    }

    private void handleHeaderAction(String command) {
        if ("LOGOUT".equals(command)) {
            dispose();
            if (onLogout != null) {
                onLogout.run();
            }
        }
    }

    private void showPage(String pageId) {
        cardLayout.show(contentPanel, pageId);
    }

    private List<AppSidebar.NavItem> buildNavigationItems(Role role) {
        List<AppSidebar.NavItem> items = new ArrayList<>();
        items.add(new AppSidebar.NavItem("DASHBOARD", "Tableau de bord", Theme.Symbol.HOME));
        items.add(new AppSidebar.NavItem("PATIENTS", "Patients", Theme.Symbol.PATIENT));
        items.add(new AppSidebar.NavItem("ACTES", "Actes dentaires", Theme.Symbol.CONSULTATION));
        items.add(new AppSidebar.NavItem("MEDICAMENTS", "Médicaments", Theme.Symbol.PRESCRIPTION));
        if (role == Role.ADMIN) {
            items.add(new AppSidebar.NavItem("USERS", "Utilisateurs", Theme.Symbol.USERS));
        }
        return items;
    }

    private void registerModulePanels() {
        contentPanel.add(buildDashboardPanel(), "DASHBOARD");
        contentPanel.add(buildPatientsPanel(), "PATIENTS");
        contentPanel.add(buildActesPanel(), "ACTES");
        contentPanel.add(buildMedicamentsLauncherPanel(), "MEDICAMENTS");
        contentPanel.add(buildUsersPanel(), "USERS");
    }

    private JPanel buildDashboardPanel() {
        var panel = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        panel.setOpaque(false);

        var title = new JLabel("Bonjour, " + principal.nom());
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.TEXT);
        panel.add(title, BorderLayout.NORTH);

        var ctx = ApplicationContext.getInstance();
        int patientsCount = safeCount(() -> ctx.getBean(PatientService.class).getPatientsSortedByName().size());
        int actesCount = safeCount(() -> ctx.getBean(ActeService.class).findAll().size());
        int medicamentsCount = safeCount(() -> ctx.getBean(MedicamentService.class).findAll().size());
        int usersCount = safeCount(() -> ctx.getBean(UserService.class).findAll().size());

        var cards = new JPanel(new GridLayout(1, 4, Theme.SPACE_MD, Theme.SPACE_MD));
        cards.setOpaque(false);
        cards.add(metricCard("Patients", String.valueOf(patientsCount), Theme.Symbol.PATIENT));
        cards.add(metricCard("Actes dentaires", String.valueOf(actesCount), Theme.Symbol.CONSULTATION));
        cards.add(metricCard("Médicaments", String.valueOf(medicamentsCount), Theme.Symbol.PRESCRIPTION));
        cards.add(metricCard("Utilisateurs", String.valueOf(usersCount), Theme.Symbol.USERS));

        var holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(cards, BorderLayout.NORTH);
        panel.add(holder, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildPatientsPanel() {
        String[] columns = {"ID", "Nom", "Prénom", "Âge", "Email", "Téléphone"};
        var model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        var service = ApplicationContext.getInstance().getBean(PatientService.class);
        if (service != null) {
            try {
                for (Patient p : service.getPatientsSortedByName()) {
                    model.addRow(new Object[]{
                            p.getIdPatient(), p.getNom(), p.getPrenom(), p.getAge(), p.getEmail(), p.getTel()
                    });
                }
            } catch (Exception ignored) {
                // Keep empty table on transient DB error
            }
        }
        return tableCard("Patients enregistrés", model);
    }

    private JPanel buildActesPanel() {
        String[] columns = {"ID", "Code", "Libellé", "Prix de base (MAD)", "Actif"};
        var model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        var service = ApplicationContext.getInstance().getBean(ActeService.class);
        if (service != null) {
            try {
                for (ActeSummaryDto a : service.findAll()) {
                    model.addRow(new Object[]{
                            a.idActe(), a.code(), a.libelle(), a.prixDeBase(), a.actif()
                    });
                }
            } catch (Exception ignored) {
                // Keep empty table on transient DB error
            }
        }
        return tableCard("Catalogue des actes dentaires", model);
    }

    private JPanel buildUsersPanel() {
        String[] columns = {"ID", "Nom", "Email", "Rôle"};
        var model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        var service = ApplicationContext.getInstance().getBean(UserService.class);
        if (service != null) {
            try {
                for (User u : service.findAll()) {
                    model.addRow(new Object[]{u.getId(), u.getNom(), u.getEmail(), u.getRole()});
                }
            } catch (Exception ignored) {
                // Keep empty table on transient DB error
            }
        }
        return tableCard("Comptes utilisateurs", model);
    }

    private JPanel buildMedicamentsLauncherPanel() {
        var panel = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());

        var heading = new JLabel("Gestion du catalogue des médicaments");
        heading.setFont(Theme.font(Font.BOLD, 22));
        heading.setForeground(Theme.TEXT);

        var openBtn = Theme.actionButton("Ouvrir la vue Médicaments", Theme.Symbol.PRESCRIPTION, true);
        openBtn.addActionListener(e -> {
            var service = ApplicationContext.getInstance().getBean(MedicamentService.class);
            if (service != null) {
                var view = new MedicamentView();
                new MedicamentController(view, service);
                view.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                view.setVisible(true);
            }
        });

        var actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(openBtn);

        panel.add(heading, BorderLayout.NORTH);
        panel.add(actions, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel tableCard(String headingText, DefaultTableModel model) {
        var card = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        var heading = new JLabel(headingText);
        heading.setFont(Theme.font(Font.BOLD, 20));
        heading.setForeground(Theme.TEXT);

        var table = new JTable(model);
        table.setRowHeight(30);
        table.setFont(Theme.font(Font.PLAIN, 14));
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 14));

        card.add(heading, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    private static JPanel metricCard(String label, String value, Theme.Symbol symbol) {
        var card = new JPanel(new BorderLayout(Theme.SPACE_SM, Theme.SPACE_XS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD)));

        var iconLabel = new JLabel(Theme.symbol(symbol, 28, Theme.ACCENT));
        var valueLabel = new JLabel(value);
        valueLabel.setFont(Theme.font(Font.BOLD, 28));
        valueLabel.setForeground(Theme.PRIMARY);

        var titleLabel = new JLabel(label);
        titleLabel.setFont(Theme.font(Font.PLAIN, 14));
        titleLabel.setForeground(Theme.TEXT_MUTED);

        var textBox = new JPanel(new GridLayout(2, 1));
        textBox.setOpaque(false);
        textBox.add(valueLabel);
        textBox.add(titleLabel);

        card.add(iconLabel, BorderLayout.WEST);
        card.add(textBox, BorderLayout.CENTER);
        return card;
    }

    private static int safeCount(java.util.concurrent.Callable<Integer> supplier) {
        try {
            Integer result = supplier.call();
            return result == null ? 0 : result;
        } catch (Exception e) {
            return 0;
        }
    }

    private static String roleTitle(Role role) {
        if (role == null) {
            return "Utilisateur";
        }
        return switch (role) {
            case ADMIN -> "Administrateur";
            case MEDECIN -> "Médecin";
            case SECRETAIRE -> "Secrétaire";
        };
    }
}
