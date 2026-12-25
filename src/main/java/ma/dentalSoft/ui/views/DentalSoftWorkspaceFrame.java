
package ma.dentalSoft.ui.views;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.Medicament;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.UserStatsDTO;
import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.service.api.ActeService;
import ma.dentalSoft.service.api.FactureService;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.api.PatientService;
import ma.dentalSoft.service.api.UserService;
import ma.dentalSoft.domain.Ordonnance;
import ma.dentalSoft.domain.Prescription;
import ma.dentalSoft.service.api.OrdonnanceService;
import ma.dentalSoft.ui.controllers.OrdonnanceController;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.controllers.FactureController;
import ma.dentalSoft.ui.controllers.MedicamentController;
import ma.dentalSoft.ui.controllers.RDVController;
import ma.dentalSoft.ui.controllers.UserController;
import ma.dentalSoft.ui.panels.FacturationPanel;
import ma.dentalSoft.ui.panels.UserManagementPanel;
import ma.dentalSoft.ui.palette.Theme;
import ma.dentalSoft.ui.palette.charts.BarChartPanel;
import ma.dentalSoft.ui.palette.charts.DonutChartPanel;
import ma.dentalSoft.ui.palette.components.RoundedPanel;
import ma.dentalSoft.ui.views.OrdonnanceView;
import ma.dentalSoft.ui.views.MedicamentCatalogPanel;
import ma.dentalSoft.domain.Certificat;
import ma.dentalSoft.service.api.CertificatService;
import ma.dentalSoft.ui.controllers.CertificatController;
import ma.dentalSoft.service.api.PrescriptionService;
import ma.dentalSoft.ui.controllers.PrescriptionController;
import ma.dentalSoft.ui.palette.fields.CustomTextField;
import ma.dentalSoft.ui.palette.layout.AppFooter;
import ma.dentalSoft.ui.palette.layout.AppHeader;
import ma.dentalSoft.ui.palette.layout.AppSidebar;
import ma.dentalSoft.ui.panels.AgendaPanel;
import ma.dentalSoft.ui.panels.RdvBookingPanel;
import ma.dentalSoft.ui.panels.ActeCatalogPanel;
import ma.dentalSoft.ui.panels.ConsultationPanel;

/**
 * Fenêtre principale DentalSoft modernisée :
 * thème Clair/Sombre dynamique,
 * tableau de bord avec graphiques Java2D
 * et vues filtrables pour chaque module.
 */
public class DentalSoftWorkspaceFrame extends JFrame {

    private final transient UserPrincipal principal;
    private final transient Runnable onLogout;

    private CardLayout cardLayout;
    private JPanel contentPanel;
    private AppSidebar sidebar;
    private AppFooter footer;

    private String currentPage = "DASHBOARD";

    public DentalSoftWorkspaceFrame(
            UserPrincipal principal,
            Runnable onLogout) {

        this.principal = principal;
        this.onLogout = onLogout;

        Theme.install();

        setTitle("DentalSoft — Espace " + roleTitle(principal.role()));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1020, 660));
        setLocationRelativeTo(null);

        rebuildWorkspace();
    }

    private void rebuildWorkspace() {

        if (footer != null) {
            footer.stopClock();
        }

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(Theme.background());

        contentPanel.setBorder(new EmptyBorder(
                Theme.SPACE_MD,
                Theme.SPACE_MD,
                Theme.SPACE_MD,
                Theme.SPACE_MD
        ));

        var root = new JPanel(new BorderLayout());
        root.setBackground(Theme.background());

        var header = new AppHeader(
                principal,
                this::handleHeaderAction
        );

        var navItems = buildNavigationItems(principal.role());

        sidebar = new AppSidebar(navItems, this::showPage);
        footer = new AppFooter();

        registerModulePanels();

        root.add(header, BorderLayout.NORTH);
        root.add(sidebar, BorderLayout.WEST);
        root.add(contentPanel, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);

        sidebar.select(currentPage);
        cardLayout.show(contentPanel, currentPage);

        revalidate();
        repaint();
    }

    @Override
    public void dispose() {

        if (footer != null) {
            footer.stopClock();
        }

        super.dispose();
    }

    private void handleHeaderAction(String command) {

        if ("TOGGLE_THEME".equals(command)) {

            Theme.toggleMode();
            rebuildWorkspace();

        } else if ("LOGOUT".equals(command)) {

            dispose();

            if (onLogout != null) {
                onLogout.run();
            }
        }
    }

    private void showPage(String pageId) {

        this.currentPage = pageId;
        if ("DASHBOARD".equals(pageId) && principal.role() == Role.ADMIN) {
            contentPanel.add(buildAdminDashboardPanel(), "DASHBOARD");
            contentPanel.revalidate();
        }
        cardLayout.show(contentPanel, pageId);
    }

    // ==================== NAVIGATION ====================

    private List<AppSidebar.NavItem> buildNavigationItems(Role role) {

        List<AppSidebar.NavItem> items = new ArrayList<>();

        items.add(new AppSidebar.NavItem(
                "DASHBOARD",
                "Tableau de bord",
                Theme.Symbol.HOME
        ));

        // ADMIN : uniquement tableau de bord et utilisateurs.
        if (role == Role.ADMIN) {
            items.add(new AppSidebar.NavItem(
                    "USERS",
                    "Utilisateurs",
                    Theme.Symbol.USERS
            ));
            return items;
        }

        // Modules communs au médecin et à la secrétaire.
        items.add(new AppSidebar.NavItem(
                "PATIENTS",
                "Patients",
                Theme.Symbol.PATIENT
        ));

        items.add(new AppSidebar.NavItem(
                "ACTES",
                "Actes dentaires",
                Theme.Symbol.CONSULTATION
        ));

        items.add(new AppSidebar.NavItem(
                "FACTURES",
                "Facturation",
                Theme.Symbol.FINANCE
        ));

        // Modules réservés au médecin.
        if (role == Role.MEDECIN) {

            items.add(new AppSidebar.NavItem(
                    "CONSULTATIONS",
                    "Consultations",
                    Theme.Symbol.CONSULTATION
            ));

            items.add(new AppSidebar.NavItem(
                    "MEDICAMENTS",
                    "Médicaments",
                    Theme.Symbol.PRESCRIPTION
            ));

            items.add(new AppSidebar.NavItem(
                    "ORDONNANCES",
                    "Ordonnances",
                    Theme.Symbol.PRESCRIPTION
            ));

            items.add(new AppSidebar.NavItem(
                    "PRESCRIPTIONS",
                    "Prescriptions",
                    Theme.Symbol.PRESCRIPTION
            ));

            items.add(new AppSidebar.NavItem(
                    "CERTIFICATS",
                    "Certificats",
                    Theme.Symbol.PRESCRIPTION
            ));

            items.add(new AppSidebar.NavItem(
                    "ODONTOGRAMME",
                    "Odontogramme",
                    Theme.Symbol.CONSULTATION
            ));

            items.add(new AppSidebar.NavItem(
                    "DOCUMENTS",
                    "Documents & Radios",
                    Theme.Symbol.PATIENT
            ));
        }

        // Modules réservés à la secrétaire.
        if (role == Role.SECRETAIRE) {

            items.add(new AppSidebar.NavItem(
                    "STOCK",
                    "Stock",
                    Theme.Symbol.FINANCE
            ));

            items.add(new AppSidebar.NavItem(
                    "RDV_GESTION",
                    "Gestion des rendez-vous",
                    Theme.Symbol.CALENDAR
            ));
        }

        return items;
    }

    // ==================== INITIALISATION DES PANNEAUX ====================


    private void registerModulePanels() {

        // ADMIN : uniquement tableau de bord et utilisateurs.
        if (principal.role() == Role.ADMIN) {

            contentPanel.add(buildAdminDashboardPanel(), "DASHBOARD");
            contentPanel.add(buildUsersPanel(), "USERS");

            return;
        }

        // Modules communs au médecin et à la secrétaire.
        contentPanel.add(buildDashboardPanel(), "DASHBOARD");
        contentPanel.add(buildPatientsPanel(), "PATIENTS");
        contentPanel.add(buildActesPanel(), "ACTES");
        contentPanel.add(buildFacturesPanel(), "FACTURES");

        // Modules réservés au médecin.
        if (principal.role() == Role.MEDECIN) {

            contentPanel.add(buildConsultationsPanel(), "CONSULTATIONS");
            contentPanel.add(buildMedicamentsPanel(), "MEDICAMENTS");
            contentPanel.add(buildOrdonnancesPanel(), "ORDONNANCES");
            contentPanel.add(buildPrescriptionsPanel(), "PRESCRIPTIONS");
            contentPanel.add(buildCertificatsPanel(), "CERTIFICATS");

            contentPanel.add(
                    Personne3Modules.odontogramme(),
                    "ODONTOGRAMME"
            );

            contentPanel.add(
                    Personne3Modules.documents(),
                    "DOCUMENTS"
            );
        }

        // Agenda accessible au médecin et à la secrétaire.
        if (principal.role() == Role.MEDECIN
                || principal.role() == Role.SECRETAIRE) {

            RDVController rdvController =
                    ApplicationContext.getInstance()
                            .getBean(RDVController.class);

            contentPanel.add(
                    new AgendaPanel(rdvController, principal),
                    "AGENDA"
            );

            // Gestion des rendez-vous réservée à la secrétaire.
            if (principal.role() == Role.SECRETAIRE) {
                contentPanel.add(
                        new RdvBookingPanel(rdvController),
                        "RDV_GESTION"
                );
            }
        }

        // Stock réservé à la secrétaire.
        if (principal.role() == Role.SECRETAIRE) {
            contentPanel.add(
                    Personne3Modules.stock(principal.id()),
                    "STOCK"
            );
        }
    }


    // ==================== DASHBOARD ADMIN (UTILISATEURS) ====================

    private JPanel buildAdminDashboardPanel() {
        var panel = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        panel.setOpaque(false);

        var banner = new RoundedPanel(
                new BorderLayout(16, 0),
                16,
                Theme.surface(),
                Theme.border()
        );
        banner.setBorder(new EmptyBorder(18, 22, 18, 22));

        var leftText = new JPanel(new GridLayout(2, 1, 0, 4));
        leftText.setOpaque(false);

        var greeting = new JLabel("Bonjour, " + principal.nom());
        greeting.setFont(Theme.font(Font.BOLD, 24));
        greeting.setForeground(Theme.text());

        String today = LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE dd MMMM yyyy", Locale.FRENCH)
        );
        var sub = new JLabel("Espace Administrateur — Gestion des Utilisateurs  •  " + capitalize(today));
        sub.setFont(Theme.font(Font.PLAIN, 13));
        sub.setForeground(Theme.textMuted());

        leftText.add(greeting);
        leftText.add(sub);

        var manageBtn = Theme.actionButton("Gérer les utilisateurs", Theme.Symbol.USERS, true);
        manageBtn.addActionListener(e -> {
            sidebar.select("USERS");
            showPage("USERS");
        });

        var refreshBtn = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        refreshBtn.addActionListener(e -> rebuildWorkspace());

        var rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        rightWrap.setOpaque(false);
        rightWrap.add(manageBtn);
        rightWrap.add(refreshBtn);

        banner.add(leftText, BorderLayout.CENTER);
        banner.add(rightWrap, BorderLayout.EAST);

        UserStatsDTO stats = loadUserStats();

        var kpis = new JPanel(new GridLayout(1, 4, Theme.SPACE_SM, Theme.SPACE_SM));
        kpis.setOpaque(false);

        kpis.add(metricCard(
                "Utilisateurs",
                String.valueOf(stats.total()),
                "Comptes enregistrés",
                Theme.Symbol.USERS,
                Theme.primary()
        ));
        kpis.add(metricCard(
                "Administrateurs",
                String.valueOf(stats.admins()),
                "Gestion des accès",
                Theme.Symbol.INSURANCE,
                Theme.accent()
        ));
        kpis.add(metricCard(
                "Médecins",
                String.valueOf(stats.medecins()),
                "Praticiens du cabinet",
                Theme.Symbol.CONSULTATION,
                Theme.SUCCESS
        ));
        kpis.add(metricCard(
                "Secrétaires",
                String.valueOf(stats.secretaires()),
                "Accueil & planning",
                Theme.Symbol.PROFILE,
                Theme.WARNING
        ));

        List<BarChartPanel.Entry> roleBars = List.of(
                new BarChartPanel.Entry("Administrateurs", stats.admins()),
                new BarChartPanel.Entry("Médecins", stats.medecins()),
                new BarChartPanel.Entry("Secrétaires", stats.secretaires())
        );

        var barChart = new BarChartPanel(
                "Répartition des comptes par rôle",
                "",
                roleBars
        );

        List<DonutChartPanel.Slice> slices = List.of(
                new DonutChartPanel.Slice("Administrateurs", stats.admins(), Theme.accent()),
                new DonutChartPanel.Slice("Médecins", stats.medecins(), Theme.SUCCESS),
                new DonutChartPanel.Slice("Secrétaires", stats.secretaires(), Theme.WARNING)
        );

        var donutChart = new DonutChartPanel(
                "Structure des accès du cabinet",
                "Comptes",
                slices
        );

        var chartsRow = new JPanel(new GridLayout(1, 2, Theme.SPACE_MD, Theme.SPACE_MD));
        chartsRow.setOpaque(false);
        chartsRow.add(barChart);
        chartsRow.add(donutChart);

        var body = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        body.setOpaque(false);
        body.add(kpis, BorderLayout.NORTH);
        body.add(chartsRow, BorderLayout.CENTER);

        panel.add(banner, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);

        return panel;
    }

    private UserStatsDTO loadUserStats() {
        try {
            var controller = ApplicationContext.getInstance().getBean(UserController.class);
            if (controller != null) {
                return controller.getStatistiques();
            }
        } catch (Exception ignored) {
            // Fallback to zeroed stats if DB is unavailable
        }
        return new UserStatsDTO(0, 0, 0, 0);
    }

    // ==================== DASHBOARD ====================

    private JPanel buildDashboardPanel() {

        var panel = new JPanel(
                new BorderLayout(0, Theme.SPACE_MD)
        );

        panel.setOpaque(false);

        var banner = new RoundedPanel(
                new BorderLayout(16, 0),
                16,
                Theme.surface(),
                Theme.border()
        );

        banner.setBorder(
                new EmptyBorder(18, 22, 18, 22)
        );

        var leftText = new JPanel(
                new GridLayout(2, 1, 0, 4)
        );

        leftText.setOpaque(false);

        var greeting = new JLabel(
                "Bonjour, " + principal.nom()
        );

        greeting.setFont(Theme.font(Font.BOLD, 24));
        greeting.setForeground(Theme.text());

        String today = LocalDate.now().format(
                DateTimeFormatter.ofPattern(
                        "EEEE dd MMMM yyyy",
                        Locale.FRENCH
                )
        );

        var sub = new JLabel(
                "Espace " + roleTitle(principal.role())
                        + "  •  " + capitalize(today)
        );

        sub.setFont(Theme.font(Font.PLAIN, 13));
        sub.setForeground(Theme.textMuted());

        leftText.add(greeting);
        leftText.add(sub);

        var refreshBtn = Theme.actionButton(
                "Actualiser",
                Theme.Symbol.REFRESH,
                false
        );

        refreshBtn.addActionListener(
                e -> rebuildWorkspace()
        );

        var rightWrap = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 0, 4)
        );

        rightWrap.setOpaque(false);
        rightWrap.add(refreshBtn);

        banner.add(leftText, BorderLayout.CENTER);
        banner.add(rightWrap, BorderLayout.EAST);

        var ctx = ApplicationContext.getInstance();

        List<Patient> patients = safeList(
                () -> ctx.getBean(PatientService.class)
                        .getPatientsSortedByName()
        );

        List<ActeSummaryDto> actes = safeList(
                () -> ctx.getBean(ActeService.class).findAll()
        );

        List<Medicament> medicaments = safeList(
                () -> ctx.getBean(MedicamentService.class).findAll()
        );

        List<User> users = safeList(
                () -> ctx.getBean(UserService.class).findAll()
        );

        var kpis = new JPanel(
                new GridLayout(
                        1,
                        4,
                        Theme.SPACE_SM,
                        Theme.SPACE_SM
                )
        );

        kpis.setOpaque(false);

        kpis.add(metricCard(
                "Patients",
                String.valueOf(patients.size()),
                "Dossiers actifs",
                Theme.Symbol.PATIENT,
                Theme.accent()
        ));

        kpis.add(metricCard(
                "Actes dentaires",
                String.valueOf(actes.size()),
                "Catalogue tarifaire",
                Theme.Symbol.CONSULTATION,
                Theme.primary()
        ));

        kpis.add(metricCard(
                "Médicaments",
                String.valueOf(medicaments.size()),
                "Références disponibles",
                Theme.Symbol.PRESCRIPTION,
                Theme.SUCCESS
        ));

        kpis.add(metricCard(
                "Utilisateurs",
                String.valueOf(users.size()),
                "Comptes du cabinet",
                Theme.Symbol.USERS,
                Theme.WARNING
        ));

        List<BarChartPanel.Entry> topActes = actes.stream()
                .filter(a -> a.prixDeBase() != null)
                .sorted(
                        Comparator.comparing(
                                ActeSummaryDto::prixDeBase
                        ).reversed()
                )
                .limit(6)
                .map(a -> new BarChartPanel.Entry(
                        a.libelle(),
                        a.prixDeBase().doubleValue()
                ))
                .toList();

        var barChart = new BarChartPanel(
                "Tarifs des principaux actes (MAD)",
                "",
                topActes
        );

        List<DonutChartPanel.Slice> slices = List.of(

                new DonutChartPanel.Slice(
                        "Patients",
                        patients.size(),
                        Theme.accent()
                ),

                new DonutChartPanel.Slice(
                        "Actes dentaires",
                        actes.size(),
                        Theme.primary()
                ),

                new DonutChartPanel.Slice(
                        "Médicaments",
                        medicaments.size(),
                        Theme.SUCCESS
                ),

                new DonutChartPanel.Slice(
                        "Utilisateurs",
                        users.size(),
                        Theme.WARNING
                )
        );

        var donutChart = new DonutChartPanel(
                "Ressources du cabinet",
                "Total",
                slices
        );

        var chartsRow = new JPanel(
                new GridLayout(
                        1,
                        2,
                        Theme.SPACE_MD,
                        Theme.SPACE_MD
                )
        );

        chartsRow.setOpaque(false);
        chartsRow.add(barChart);
        chartsRow.add(donutChart);

        var body = new JPanel(
                new BorderLayout(0, Theme.SPACE_MD)
        );

        body.setOpaque(false);
        body.add(kpis, BorderLayout.NORTH);
        body.add(chartsRow, BorderLayout.CENTER);

        panel.add(banner, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);

        return panel;
    }

    // ==================== PATIENTS ====================

    private JPanel buildPatientsPanel() {

        String[] columns = {
                "ID",
                "Nom",
                "Prénom",
                "Âge",
                "Email",
                "Téléphone"
        };

        var model = readOnlyModel(columns);

        var service = ApplicationContext.getInstance()
                .getBean(PatientService.class);

        for (Patient p : safeList(
                () -> service.getPatientsSortedByName()
        )) {

            model.addRow(new Object[]{
                    p.getIdPatient(),
                    p.getNom(),
                    p.getPrenom(),
                    p.getAge() + " ans",
                    p.getEmail(),
                    p.getTel()
            });
        }

        return searchableTablePage(
                "Patients enregistrés",
                "Liste complète des patients du cabinet",
                "Rechercher un patient (nom, prénom, email)...",
                model,
                -1,
                null
        );
    }

    // ==================== ACTES ====================

    private JPanel buildActesPanel() {
        var card = new RoundedPanel(new BorderLayout(0, Theme.SPACE_SM), 16, Theme.surface(), Theme.border());
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        var titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        var heading = new JLabel("Catalogue des actes dentaires");
        heading.setFont(Theme.font(Font.BOLD, 20));
        heading.setForeground(Theme.text());
        boolean admin = principal.role() == Role.ADMIN;
        var subtitle = new JLabel(admin
                ? "Créer, modifier et supprimer les actes et tarifs de référence du cabinet"
                : "Actes et tarifs de référence du cabinet (consultation seule)");
        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.textMuted());
        titles.add(heading);
        titles.add(subtitle);
        card.add(titles, BorderLayout.NORTH);

        var controller = ApplicationContext.getInstance().getBean(ActeController.class);
        if (controller == null) {
            card.add(new JLabel("Module Actes indisponible (vérifiez la configuration et la base de données)."),
                    BorderLayout.CENTER);
        } else {
            // Édition réservée à l'Admin ; les autres rôles consultent le catalogue.
            card.add(new ActeCatalogPanel(controller, admin), BorderLayout.CENTER);
        }
        return card;
    }

    // ==================== CONSULTATIONS ====================

    private JPanel buildConsultationsPanel() {
        var card = new RoundedPanel(new BorderLayout(0, Theme.SPACE_SM), 16, Theme.surface(), Theme.border());
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        var titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        var heading = new JLabel("Consultations & actes réalisés");
        heading.setFont(Theme.font(Font.BOLD, 20));
        heading.setForeground(Theme.text());
        var subtitle = new JLabel(
                "Démarrer une consultation (avec ou sans RDV), ajouter des actes par dent, clôturer ou annuler");
        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.textMuted());
        titles.add(heading);
        titles.add(subtitle);
        card.add(titles, BorderLayout.NORTH);

        var ctx = ApplicationContext.getInstance();
        var consultationController = ctx.getBean(ConsultationController.class);
        var acteController = ctx.getBean(ActeController.class);
        if (consultationController == null || acteController == null) {
            card.add(new JLabel(
                            "Module Consultations indisponible (vérifiez la configuration et la base de données)."),
                    BorderLayout.CENTER);
        } else {
            card.add(new ConsultationPanel(consultationController, acteController), BorderLayout.CENTER);
        }
        return card;
    }

    // ==================== FACTURATION ====================

    private JPanel buildFacturesPanel() {
        var ctx = ApplicationContext.getInstance();
        var controller = ctx.getBean(FactureController.class);
        if (controller != null) {
            return new FacturationPanel(controller, principal.role());
        }
        String[] columns = {"ID", "Consultation", "Date", "Montant total", "Montant payé", "Reste à payer", "Statut"};
        var model = readOnlyModel(columns);
        var service = ctx.getBean(FactureService.class);
        List<Facture> factures = safeList(() -> service.findAll());
        for (Facture f : factures) {

            model.addRow(new Object[]{
                    f.getId(),
                    "#" + f.getIdConsultation(),
                    Theme.formatDate(f.getDate()),
                    formatMoney(f.getMontantTotal()),
                    formatMoney(f.getMontantPaye()),
                    formatMoney(f.getResteAPayer()),
                    f.getStatut() == null
                            ? "-"
                            : f.getStatut().name()
            });
        }

        return searchableTablePage(
                "Facturation & Paiements",
                factures.isEmpty()
                        ? "Aucune facture enregistrée pour le moment"
                        : factures.size() + " facture(s) enregistrée(s)",
                "Filtrer les factures...",
                model,
                6,
                null
        );
    }

    // ==================== MEDICAMENTS ====================

    private JPanel buildMedicamentsPanel() {

        String[] columns = {
                "ID",
                "Nom du médicament",
                "Fournisseur",
                "Prix estimé"
        };

        var model = readOnlyModel(columns);

        var service = ApplicationContext.getInstance()
                .getBean(MedicamentService.class);

        for (Medicament m : safeList(
                () -> service.findAll()
        )) {

            model.addRow(new Object[]{
                    m.getId(),
                    m.getNom(),
                    m.getFournisseur() == null
                            ? "—"
                            : m.getFournisseur(),
                    formatMoney(m.getPrixEstime())
            });
        }

        var openCrudBtn = Theme.actionButton(
                "Gérer (CRUD complet)",
                Theme.Symbol.PRESCRIPTION,
                true
        );

        openCrudBtn.addActionListener(e -> {

            if (service != null) {
                var view = new MedicamentCatalogPanel();
                new MedicamentController(view, service);

                JFrame frame = new JFrame("Gestion des médicaments");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(view);
                frame.setSize(1000, 650);
                frame.setLocationRelativeTo(this);
                frame.setVisible(true);
            }
        });

        return searchableTablePage(
                "Catalogue des médicaments",
                "Références pharmaceutiques prescrites au cabinet",
                "Rechercher un médicament ou fournisseur...",
                model,
                -1,
                openCrudBtn
        );
    }

    // ==================== ORDONNANCES ====================

    private JPanel buildOrdonnancesPanel() {
        String[] columns = {"ID", "Date", "ID Consultation"};
        var model = readOnlyModel(columns);

        var service = ApplicationContext.getInstance()
                .getBean(OrdonnanceService.class);

        List<Ordonnance> ordonnances = safeList(() -> service.findAll());

        for (Ordonnance o : ordonnances) {
            model.addRow(new Object[]{
                    o.getId(),
                    o.getDate(),
                    o.getIdConsultation()
            });
        }

        var openCrudBtn = Theme.actionButton(
                "Gérer les ordonnances",
                Theme.Symbol.PRESCRIPTION,
                true
        );

        openCrudBtn.addActionListener(e -> {
            if (service != null) {
                var view = new OrdonnanceView();
                new OrdonnanceController(view, service);

                JFrame frame = new JFrame("Gestion des ordonnances");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(view);
                frame.setSize(1000, 650);
                frame.setLocationRelativeTo(this);
                frame.setVisible(true);
            }
        });

        return searchableTablePage(
                "Gestion des ordonnances",
                ordonnances.size() + " ordonnance(s) enregistrée(s)",
                "Rechercher une ordonnance...",
                model,
                -1,
                openCrudBtn
        );
    }

    private JPanel buildCertificatsPanel() {
        String[] columns = {
                "ID", "Date", "Contenu", "Durée repos", "ID Consultation"
        };

        var model = readOnlyModel(columns);

        var service = ApplicationContext.getInstance()
                .getBean(CertificatService.class);

        List<Certificat> certificats = safeList(() -> service.findAll());

        for (Certificat c : certificats) {
            model.addRow(new Object[]{
                    c.getId(),
                    c.getDate(),
                    c.getContenu(),
                    c.getDureeRepos(),
                    c.getIdConsultation()
            });
        }

        var openCrudBtn = Theme.actionButton(
                "Gérer les certificats",
                Theme.Symbol.PRESCRIPTION,
                true
        );

        openCrudBtn.addActionListener(e -> {
            if (service != null) {
                var view = new CertificatView();
                new CertificatController(view, service);

                JFrame frame = new JFrame("Gestion des certificats");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(view);
                frame.setSize(1000, 650);
                frame.setLocationRelativeTo(this);
                frame.setVisible(true);
            }
        });

        return searchableTablePage(
                "Gestion des certificats",
                certificats.size() + " certificat(s) enregistré(s)",
                "Rechercher un certificat...",
                model,
                -1,
                openCrudBtn
        );
    }

    private JPanel buildPrescriptionsPanel() {
        String[] columns = {"ID", "Posologie", "ID Ordonnance", "ID Médicament"};
        var model = readOnlyModel(columns);

        var service = ApplicationContext.getInstance()
                .getBean(PrescriptionService.class);

        List<Prescription> prescriptions = safeList(() -> service.findAll());

        for (Prescription p : prescriptions) {
            model.addRow(new Object[]{
                    p.getId(),
                    p.getPosologie(),
                    p.getIdOrdonnance(),
                    p.getIdMedicament()
            });
        }

        var openCrudBtn = Theme.actionButton(
                "Gérer les prescriptions",
                Theme.Symbol.PRESCRIPTION,
                true
        );

        openCrudBtn.addActionListener(e -> {
            if (service != null) {
                var view = new PrescriptionView();
                new PrescriptionController(view, service);

                JFrame frame = new JFrame("Gestion des prescriptions");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(view);
                frame.setSize(1000, 650);
                frame.setLocationRelativeTo(this);
                frame.setVisible(true);
            }
        });

        return searchableTablePage(
                "Gestion des prescriptions",
                prescriptions.size() + " prescription(s) enregistrée(s)",
                "Rechercher une prescription...",
                model,
                -1,
                openCrudBtn
        );
    }

    // ==================== UTILISATEURS ====================

    private JPanel buildUsersPanel() {

        var controller = ApplicationContext.getInstance()
                .getBean(UserController.class);

        if (controller != null) {
            return new UserManagementPanel(
                    controller,
                    principal,
                    () -> {
                        if (principal.role() == Role.ADMIN) {
                            contentPanel.add(buildAdminDashboardPanel(), "DASHBOARD");
                            contentPanel.revalidate();
                        }
                    }
            );
        }

        String[] columns = {
                "ID",
                "Nom complet",
                "Adresse email",
                "Rôle"
        };

        var model = readOnlyModel(columns);

        var service = ApplicationContext.getInstance()
                .getBean(UserService.class);

        for (User u : safeList(
                () -> service.findAll()
        )) {

            model.addRow(new Object[]{
                    u.getId(),
                    u.getNom(),
                    u.getEmail(),
                    u.getRole() == null
                            ? "-"
                            : u.getRole().name()
            });
        }

        return searchableTablePage(
                "Comptes utilisateurs",
                "Administration des accès (Admin, Médecins, Secrétaires)",
                "Rechercher par nom, email ou rôle...",
                model,
                3,
                null
        );
    }

    // ==================== SHARED UI HELPERS ====================

    private JPanel searchableTablePage(
            String headingText,
            String subtitleText,
            String searchHint,
            DefaultTableModel model,
            int badgeColumn,
            Component extraAction) {

        var card = new RoundedPanel(
                new BorderLayout(0, Theme.SPACE_MD),
                16,
                Theme.surface(),
                Theme.border()
        );

        card.setBorder(
                new EmptyBorder(20, 22, 20, 22)
        );

        var topBar = new JPanel(
                new BorderLayout(12, 0)
        );

        topBar.setOpaque(false);

        var titles = new JPanel(
                new GridLayout(2, 1, 0, 2)
        );

        titles.setOpaque(false);

        var heading = new JLabel(headingText);

        heading.setFont(Theme.font(Font.BOLD, 20));
        heading.setForeground(Theme.text());

        var subtitle = new JLabel(subtitleText);

        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.textMuted());

        titles.add(heading);
        titles.add(subtitle);

        var controls = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );

        controls.setOpaque(false);

        var searchField = new CustomTextField(searchHint);

        Theme.style(searchField);

        searchField.setPreferredSize(
                new Dimension(280, 40)
        );

        controls.add(searchField);

        var refreshBtn = Theme.actionButton(
                "Actualiser",
                Theme.Symbol.REFRESH,
                false
        );

        refreshBtn.addActionListener(
                e -> rebuildWorkspace()
        );

        controls.add(refreshBtn);

        if (extraAction != null) {
            controls.add(extraAction);
        }

        topBar.add(titles, BorderLayout.WEST);
        topBar.add(controls, BorderLayout.EAST);

        var table = new JTable(model);

        table.setRowHeight(38);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.border());

        table.setIntercellSpacing(
                new Dimension(0, 1)
        );

        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setForeground(Theme.text());
        table.setBackground(Theme.surface());

        table.setSelectionBackground(Theme.accentSoft());
        table.setSelectionForeground(Theme.text());

        table.getTableHeader().setFont(
                Theme.font(Font.BOLD, 12)
        );

        table.getTableHeader().setBackground(
                Theme.surfaceAlt()
        );

        table.getTableHeader().setForeground(
                Theme.textMuted()
        );

        table.getTableHeader().setPreferredSize(
                new Dimension(0, 38)
        );

        table.setFillsViewportHeight(true);

        var zebraRenderer = new ZebraCellRenderer(badgeColumn);

        for (int i = 0; i < table.getColumnCount(); i++) {

            table.getColumnModel()
                    .getColumn(i)
                    .setCellRenderer(zebraRenderer);
        }

        var sorter = new TableRowSorter<>(model);

        table.setRowSorter(sorter);

        searchField.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        filter();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        filter();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        filter();
                    }

                    private void filter() {

                        String query = searchField.getText().trim();

                        if (query.isEmpty()) {

                            sorter.setRowFilter(null);

                        } else {

                            sorter.setRowFilter(
                                    RowFilter.regexFilter(
                                            "(?i)" + Pattern.quote(query)
                                    )
                            );
                        }
                    }
                }
        );

        var scroll = new JScrollPane(table);

        scroll.setBorder(
                BorderFactory.createLineBorder(Theme.border())
        );

        scroll.getViewport().setBackground(Theme.surface());

        card.add(topBar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    // ==================== METRIC CARD ====================

    private static JPanel metricCard(
            String label,
            String value,
            String caption,
            Theme.Symbol symbol,
            Color accentColor) {

        var card = new RoundedPanel(
                new BorderLayout(14, 0),
                16,
                Theme.surface(),
                Theme.border()
        );

        card.setBorder(
                new EmptyBorder(16, 18, 16, 18)
        );

        var iconPill = new RoundedPanel(
                new BorderLayout(),
                12,
                Theme.surfaceAlt(),
                Theme.border()
        );

        iconPill.setPreferredSize(
                new Dimension(48, 48)
        );

        var iconLabel = new JLabel(
                Theme.symbol(symbol, 24, accentColor),
                SwingConstants.CENTER
        );

        iconPill.add(iconLabel, BorderLayout.CENTER);

        var iconWrap = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 0, 4)
        );

        iconWrap.setOpaque(false);
        iconWrap.add(iconPill);

        var textBox = new JPanel(
                new GridLayout(3, 1, 0, 2)
        );

        textBox.setOpaque(false);

        var titleLabel = new JLabel(label);

        titleLabel.setFont(
                Theme.font(Font.BOLD, 13)
        );

        titleLabel.setForeground(Theme.textMuted());

        var valueLabel = new JLabel(value);

        valueLabel.setFont(
                Theme.font(Font.BOLD, 28)
        );

        valueLabel.setForeground(Theme.text());

        var captionLabel = new JLabel(caption);

        captionLabel.setFont(
                Theme.font(Font.PLAIN, 11)
        );

        captionLabel.setForeground(accentColor);

        textBox.add(titleLabel);
        textBox.add(valueLabel);
        textBox.add(captionLabel);

        card.add(iconWrap, BorderLayout.WEST);
        card.add(textBox, BorderLayout.CENTER);

        return card;
    }

    // ==================== TABLE RENDERER ====================

    private static final class ZebraCellRenderer
            extends DefaultTableCellRenderer {

        private final int badgeColumn;

        private ZebraCellRenderer(int badgeColumn) {
            this.badgeColumn = badgeColumn;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {

            var comp = (JLabel) super.getTableCellRendererComponent(
                    table,
                    value,
                    isSelected,
                    hasFocus,
                    row,
                    column
            );

            comp.setBorder(
                    new EmptyBorder(0, 12, 0, 12)
            );

            if (!isSelected) {

                comp.setBackground(
                        row % 2 == 0
                                ? Theme.surface()
                                : Theme.surfaceAlt()
                );

                comp.setForeground(Theme.text());
            }

            if (column == badgeColumn && value != null) {

                String v = value.toString();

                comp.setFont(
                        Theme.font(Font.BOLD, 12)
                );

                if ("ACTIF".equals(v)
                        || StatutFacture.PAYEE.name().equals(v)
                        || Role.MEDECIN.name().equals(v)) {

                    comp.setForeground(Theme.SUCCESS);

                } else if (StatutFacture.PARTIELLE.name().equals(v)
                        || Role.SECRETAIRE.name().equals(v)) {

                    comp.setForeground(Theme.WARNING);

                } else if ("INACTIF".equals(v)
                        || StatutFacture.NON_PAYEE.name().equals(v)) {

                    comp.setForeground(Theme.ERROR);

                } else if (Role.ADMIN.name().equals(v)) {

                    comp.setForeground(Theme.primary());
                }

            } else {

                comp.setFont(
                        Theme.font(Font.PLAIN, 13)
                );
            }

            return comp;
        }
    }

    // ==================== UTILITAIRES ====================

    private static DefaultTableModel readOnlyModel(String[] columns) {

        return new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    private static <T> List<T> safeList(
            java.util.concurrent.Callable<List<T>> supplier) {

        try {

            List<T> result = supplier.call();

            return result == null
                    ? List.of()
                    : result;

        } catch (Exception e) {

            return List.of();
        }
    }

    private static String formatMoney(BigDecimal amount) {

        return amount == null
                ? "0.00 MAD"
                : amount.toPlainString() + " MAD";
    }

    private static String capitalize(String text) {

        if (text == null || text.isEmpty()) {
            return "";
        }

        return Character.toUpperCase(text.charAt(0))
                + text.substring(1);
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
