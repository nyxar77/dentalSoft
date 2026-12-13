package ma.dentalSoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import ma.dentalSoft.ui.controllers.LoginController;
import ma.dentalSoft.ui.palette.Theme;
import ma.dentalSoft.ui.palette.components.RoundedPanel;
import ma.dentalSoft.ui.palette.fields.CustomPasswordField;
import ma.dentalSoft.ui.palette.fields.CustomTextField;
import ma.dentalSoft.ui.palette.fields.PasswordInputPanel;

/** Fenêtre de connexion Swing moderne avec support mode Clair / Sombre. */
public class LoginUI extends JFrame {

    private static final String LAST_LOGIN_KEY = "lastSuccessfulLogin";
    private static final String REMEMBER_ME_KEY = "rememberMe";
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(LoginUI.class);

    private final transient LoginController controller;
    private CustomTextField loginField;
    private CustomPasswordField passwordField;
    private JLabel loginError;
    private JLabel passwordError;
    private JLabel globalError;
    private JButton loginButton;
    private JCheckBox rememberMe;

    public LoginUI(LoginController controller) {
        this.controller = controller;
        Theme.install();

        setTitle("DentalSoft — Connexion");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1040, 650);
        setMinimumSize(new Dimension(920, 600));
        setLocationRelativeTo(null);
        setResizable(false);

        rebuildContent(null, null, null);
        restoreRememberedCredentials();
        installKeyBindings();
        setVisible(false);
    }

    private void rebuildContent(String preserveLogin, char[] preservePassword, Boolean preserveRemember) {
        setContentPane(buildRoot());
        if (preserveLogin != null) {
            loginField.setText(preserveLogin);
        }
        if (preservePassword != null) {
            passwordField.setText(new String(preservePassword));
        }
        if (preserveRemember != null) {
            rememberMe.setSelected(preserveRemember);
        }
        getRootPane().setDefaultButton(loginButton);
        revalidate();
        repaint();
    }

    private void toggleTheme() {
        String currentLogin = loginField.getText();
        char[] currentPass = passwordField.getPassword();
        boolean currentRemember = rememberMe.isSelected();
        Theme.toggleMode();
        rebuildContent(currentLogin, currentPass, currentRemember);
    }

    private void loginAction(ActionEvent event) {
        clearErrors();
        controller.onLoginRequested(
                loginField.getText(),
                new String(passwordField.getPassword()));
    }

    private void cancelAction(ActionEvent event) {
        controller.onCancelRequested();
    }

    public void showFieldErrors(Map<String, String> errors) {
        if (errors == null || errors.isEmpty()) {
            return;
        }
        loginError.setText(errors.getOrDefault("login", " "));
        passwordError.setText(errors.getOrDefault("password", " "));
        globalError.setText(errors.getOrDefault("_global", " "));
        Theme.showFieldError(loginField, errors.containsKey("login"));
        Theme.showFieldError(passwordField, errors.containsKey("password"));
    }

    public void clearErrors() {
        loginError.setText(" ");
        passwordError.setText(" ");
        globalError.setText(" ");
        Theme.showFieldError(loginField, false);
        Theme.showFieldError(passwordField, false);
    }

    public void showGlobalError(String message) {
        globalError.setText(message == null || message.isBlank() ? "Erreur d'authentification" : message);
    }

    /** Mémorise uniquement l'email après authentification réussie, jamais le mot de passe. */
    public void rememberSuccessfulLogin(String login) {
        if (login == null || login.isBlank()) {
            return;
        }
        String normalized = login.trim();
        if (rememberMe.isSelected()) {
            PREFERENCES.put(LAST_LOGIN_KEY, normalized);
            PREFERENCES.putBoolean(REMEMBER_ME_KEY, true);
        } else {
            PREFERENCES.remove(LAST_LOGIN_KEY);
            PREFERENCES.putBoolean(REMEMBER_ME_KEY, false);
        }
        try {
            PREFERENCES.flush();
        } catch (Exception ignored) {
            // Best-effort persistence on read-only environments
        }
    }

    private void restoreRememberedCredentials() {
        boolean remembered = PREFERENCES.getBoolean(REMEMBER_ME_KEY, false);
        rememberMe.setSelected(remembered);
        if (remembered) {
            loginField.setText(PREFERENCES.get(LAST_LOGIN_KEY, ""));
        }
    }

    private JPanel buildRoot() {
        var root = new JPanel(new GridLayout(1, 2));
        root.setBackground(Theme.background());
        root.add(buildHeroPanel());
        root.add(buildFormPanel());
        return root;
    }

    private JPanel buildHeroPanel() {
        var panel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    Color top = Theme.isDark() ? new Color(7, 19, 38) : new Color(11, 37, 69);
                    Color bottom = Theme.isDark() ? new Color(13, 74, 78) : new Color(13, 148, 136);
                    g2.setPaint(new GradientPaint(0, 0, top, getWidth(), getHeight(), bottom));
                    g2.fillRect(0, 0, getWidth(), getHeight());

                    // Decorative translucent circles
                    g2.setColor(new Color(255, 255, 255, 16));
                    g2.fillOval(-60, -60, 260, 260);
                    g2.fillOval(getWidth() - 180, getHeight() - 180, 280, 280);
                } finally {
                    g2.dispose();
                }
            }
        };
        panel.setBorder(new EmptyBorder(44, 42, 44, 42));

        var topBrand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        topBrand.setOpaque(false);
        topBrand.add(new JLabel(Theme.logo(48)));
        var brandTitle = new JLabel("DentalSoft");
        brandTitle.setFont(Theme.font(Font.BOLD, 26));
        brandTitle.setForeground(Color.WHITE);
        topBrand.add(brandTitle);

        var center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(Box.createVerticalGlue());

        var headline = new JLabel("<html>Votre cabinet dentaire,<br>simplifié et connecté.</html>");
        headline.setFont(Theme.font(Font.BOLD, 30));
        headline.setForeground(Color.WHITE);
        headline.setAlignmentX(Component.LEFT_ALIGNMENT);

        var desc = new JLabel("<html>Gérez les patients, les actes dentaires, les médicaments,<br>"
                + "la facturation et les comptes depuis une interface unifiée.</html>");
        desc.setFont(Theme.font(Font.PLAIN, 14));
        desc.setForeground(new Color(214, 236, 245));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        center.add(headline);
        center.add(Box.createVerticalStrut(14));
        center.add(desc);
        center.add(Box.createVerticalStrut(28));
        center.add(featureBullet(Theme.Symbol.PATIENT, "Suivi complet des patients & dossiers"));
        center.add(Box.createVerticalStrut(12));
        center.add(featureBullet(Theme.Symbol.CONSULTATION, "Catalogue d'actes & tarification claire"));
        center.add(Box.createVerticalStrut(12));
        center.add(featureBullet(Theme.Symbol.FINANCE, "Tableau de bord avec graphiques en direct"));
        center.add(Box.createVerticalGlue());

        var footerNote = new JLabel("DentalSoft v1.0 • Accès sécurisé BCrypt");
        footerNote.setFont(Theme.font(Font.PLAIN, 12));
        footerNote.setForeground(new Color(185, 220, 232));

        panel.add(topBrand, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        panel.add(footerNote, BorderLayout.SOUTH);
        return panel;
    }

    private static JPanel featureBullet(Theme.Symbol symbol, String text) {
        var row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(new JLabel(Theme.symbol(symbol, 18, new Color(153, 246, 228))));
        var lbl = new JLabel(text);
        lbl.setFont(Theme.font(Font.BOLD, 13));
        lbl.setForeground(Color.WHITE);
        row.add(lbl);
        return row;
    }

    private JPanel buildFormPanel() {
        var outer = new JPanel(new BorderLayout());
        outer.setBackground(Theme.background());
        outer.setBorder(new EmptyBorder(24, 32, 28, 32));

        var topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.setOpaque(false);
        var themeToggle = Theme.actionButton(
                Theme.isDark() ? "Mode Clair" : "Mode Sombre",
                Theme.Symbol.LOGO,
                false);
        themeToggle.addActionListener(e -> toggleTheme());
        topBar.add(themeToggle);

        var card = new RoundedPanel(null, 18, Theme.surface(), Theme.border());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 30, 26, 30));

        var title = new JLabel("Connexion");
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.text());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        var subtitle = new JLabel("Entrez vos identifiants pour accéder à votre espace");
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.textMuted());
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(22));

        card.add(fieldLabel("Adresse email"));
        card.add(Box.createVerticalStrut(6));
        loginField = new CustomTextField("ex: admin@dentalsoft.ma");
        Theme.style(loginField);
        loginField.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginError = createErrorLabel(SwingConstants.LEFT);
        card.add(loginField);
        card.add(loginError);

        card.add(Box.createVerticalStrut(8));
        card.add(fieldLabel("Mot de passe"));
        card.add(Box.createVerticalStrut(6));
        var passwordInput = new PasswordInputPanel("Votre mot de passe");
        passwordInput.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField = passwordInput.getField();
        passwordError = createErrorLabel(SwingConstants.LEFT);
        card.add(passwordInput);
        card.add(passwordError);

        rememberMe = new JCheckBox("Se souvenir de mon identifiant");
        rememberMe.setOpaque(false);
        rememberMe.setFont(Theme.font(Font.PLAIN, 13));
        rememberMe.setForeground(Theme.textMuted());
        rememberMe.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(4));
        card.add(rememberMe);

        globalError = createErrorLabel(SwingConstants.CENTER);
        globalError.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(Box.createVerticalStrut(6));
        card.add(globalError);

        card.add(Box.createVerticalStrut(10));
        card.add(buildButtons());
        card.add(Box.createVerticalStrut(16));
        card.add(buildDemoQuickFill());

        var wrapper = new JPanel(new BorderLayout(0, 14));
        wrapper.setOpaque(false);
        wrapper.add(topBar, BorderLayout.NORTH);
        wrapper.add(card, BorderLayout.CENTER);
        outer.add(wrapper, BorderLayout.CENTER);
        return outer;
    }

    private static JLabel fieldLabel(String text) {
        var lbl = new JLabel(text);
        lbl.setFont(Theme.font(Font.BOLD, 13));
        lbl.setForeground(Theme.text());
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private static JLabel createErrorLabel(int alignment) {
        var label = new JLabel(" ", alignment);
        label.setFont(Theme.errorFont());
        label.setForeground(Theme.ERROR);
        label.setBorder(new EmptyBorder(3, 2, 0, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JPanel buildButtons() {
        loginButton = Theme.primaryButton("Se connecter", Theme.Icon.SIGN_IN);
        loginButton.addActionListener(this::loginAction);

        var cancelButton = Theme.secondaryButton("Quitter", Theme.Icon.CANCEL);
        cancelButton.addActionListener(this::cancelAction);

        var panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(loginButton);
        panel.add(cancelButton);
        return panel;
    }

    private JPanel buildDemoQuickFill() {
        var box = new JPanel(new BorderLayout(0, 6));
        box.setOpaque(false);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.border()),
                new EmptyBorder(12, 0, 0, 0)));

        var caption = new JLabel("Comptes de démonstration (remplissage rapide) :");
        caption.setFont(Theme.font(Font.PLAIN, 12));
        caption.setForeground(Theme.textMuted());

        var chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chips.setOpaque(false);
        chips.add(demoChip("Admin", "admin@dentalsoft.ma", "admin123"));
        chips.add(demoChip("Médecin", "salma@dentalsoft.ma", "medecin123"));
        chips.add(demoChip("Secrétaire", "secretaire@dentalsoft.ma", "sec123"));

        box.add(caption, BorderLayout.NORTH);
        box.add(chips, BorderLayout.CENTER);
        return box;
    }

    private JButton demoChip(String label, String email, String pass) {
        var btn = Theme.chipButton(label);
        btn.addActionListener(e -> {
            clearErrors();
            loginField.setText(email);
            passwordField.setText(pass);
        });
        return btn;
    }

    private void installKeyBindings() {
        InputMap inputMap = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getRootPane().getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "CANCEL");
        actionMap.put("CANCEL", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                cancelAction(event);
            }
        });
    }
}
