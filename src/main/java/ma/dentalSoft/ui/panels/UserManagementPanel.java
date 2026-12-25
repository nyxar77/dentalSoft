package ma.dentalSoft.ui.panels;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.PasswordChangeDTO;
import ma.dentalSoft.dto.RoleChangeDTO;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.dto.UserStatsDTO;
import ma.dentalSoft.dto.UserUpdateDTO;
import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.ui.controllers.UserController;
import ma.dentalSoft.ui.models.UserTableModel;
import ma.dentalSoft.ui.palette.Theme;
import ma.dentalSoft.ui.palette.alert.Alert;
import ma.dentalSoft.ui.palette.components.ModernButton;
import ma.dentalSoft.ui.palette.components.RoundedPanel;
import ma.dentalSoft.ui.palette.fields.CustomTextField;

/**
 * Panneau complet de gestion des utilisateurs (Administrateur) :
 * création, modification, recherche & filtrage par rôle, promotion/rétrogradation,
 * changement de mot de passe (BCrypt) et suppression sécurisée.
 */
public final class UserManagementPanel extends JPanel {

    private static final String ALL_ROLES_LABEL = "Tous les rôles";

    private final transient UserController userController;
    private final transient UserPrincipal currentPrincipal;
    private final transient Runnable onDataChanged;

    private final UserTableModel tableModel = new UserTableModel();
    private final JTable table = new JTable(tableModel);
    private final transient TableRowSorter<UserTableModel> sorter = new TableRowSorter<>(tableModel);

    private final CustomTextField searchField = new CustomTextField("Rechercher par nom, email ou spécialité...");
    private final JComboBox<String> roleFilterCombo = new JComboBox<>(
            new String[]{ALL_ROLES_LABEL, Role.ADMIN.name(), Role.MEDECIN.name(), Role.SECRETAIRE.name()}
    );

    private final JLabel subtitleLabel = new JLabel("Chargement des comptes...");
    private final JLabel statusLabel = new JLabel("Sélectionnez un utilisateur pour gérer son compte.");

    private JButton btnCreate;
    private JButton btnEdit;
    private JButton btnPromoteAdmin;
    private JButton btnChangeRole;
    private JButton btnChangePassword;
    private JButton btnDelete;

    public UserManagementPanel(
            UserController userController,
            UserPrincipal currentPrincipal,
            Runnable onDataChanged) {
        this.userController = Objects.requireNonNull(userController, "UserController ne peut pas être null");
        this.currentPrincipal = currentPrincipal;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, Theme.SPACE_MD));
        setOpaque(false);

        add(buildMainCard(), BorderLayout.CENTER);
        add(buildActionBar(), BorderLayout.SOUTH);

        reloadUsers();
        updateActionButtons();
    }

    public JTable getTable() {
        return table;
    }

    public void reloadUsers() {
        try {
            String query = searchField.getText() == null ? "" : searchField.getText().trim();
            Role roleFilter = selectedRoleFilter();
            List<User> users = userController.rechercherUtilisateurs(query, roleFilter);
            tableModel.setUsers(users);

            UserStatsDTO stats = userController.getStatistiques();
            subtitleLabel.setText(
                    stats.total() + " compte(s) au total  •  "
                            + stats.admins() + " Admin(s)  •  "
                            + stats.medecins() + " Médecin(s)  •  "
                            + stats.secretaires() + " Secrétaire(s)"
            );
            updateActionButtons();
        } catch (RuntimeException ex) {
            showStatusError(PanelSupport.messageOf(ex));
        }
    }

    private JPanel buildMainCard() {
        var card = new RoundedPanel(
                new BorderLayout(0, Theme.SPACE_MD),
                16,
                Theme.surface(),
                Theme.border()
        );
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        var topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        var titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);

        var heading = new JLabel("Gestion des utilisateurs");
        heading.setFont(Theme.font(Font.BOLD, 20));
        heading.setForeground(Theme.text());

        subtitleLabel.setFont(Theme.font(Font.PLAIN, 13));
        subtitleLabel.setForeground(Theme.textMuted());

        titles.add(heading);
        titles.add(subtitleLabel);

        var controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.setOpaque(false);

        Theme.style(searchField);
        searchField.setPreferredSize(new Dimension(260, 40));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                reloadUsers();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                reloadUsers();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                reloadUsers();
            }
        });

        roleFilterCombo.setFont(Theme.font(Font.PLAIN, 13));
        roleFilterCombo.setPreferredSize(new Dimension(150, 40));
        roleFilterCombo.addActionListener(e -> reloadUsers());

        var refreshBtn = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        refreshBtn.addActionListener(e -> {
            reloadUsers();
            showStatusInfo("Liste des utilisateurs actualisée.");
        });

        btnCreate = Theme.actionButton("Nouvel utilisateur", Theme.Symbol.ADD, true);
        btnCreate.addActionListener(e -> openCreateDialog());

        controls.add(searchField);
        controls.add(roleFilterCombo);
        controls.add(refreshBtn);
        controls.add(btnCreate);

        topBar.add(titles, BorderLayout.WEST);
        topBar.add(controls, BorderLayout.EAST);

        configureTable();
        var scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.border()));
        scroll.getViewport().setBackground(Theme.surface());

        card.add(topBar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void configureTable() {
        table.setRowHeight(40);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.border());
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setForeground(Theme.text());
        table.setBackground(Theme.surface());
        table.setSelectionBackground(Theme.accentSoft());
        table.setSelectionForeground(Theme.text());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowSorter(sorter);

        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12));
        table.getTableHeader().setBackground(Theme.surfaceAlt());
        table.getTableHeader().setForeground(Theme.textMuted());
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));

        var renderer = new UserCellRenderer();
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        table.getColumnModel().getColumn(UserTableModel.COL_ID).setPreferredWidth(56);
        table.getColumnModel().getColumn(UserTableModel.COL_ID).setMaxWidth(80);
        table.getColumnModel().getColumn(UserTableModel.COL_NOM).setPreferredWidth(210);
        table.getColumnModel().getColumn(UserTableModel.COL_EMAIL).setPreferredWidth(240);
        table.getColumnModel().getColumn(UserTableModel.COL_ROLE).setPreferredWidth(130);
        table.getColumnModel().getColumn(UserTableModel.COL_SPECIALITE).setPreferredWidth(190);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionButtons();
            }
        });

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && getSelectedUser() != null) {
                    openEditDialog(getSelectedUser());
                }
            }
        });
    }

    private JPanel buildActionBar() {
        var bar = new RoundedPanel(
                new BorderLayout(12, 0),
                16,
                Theme.surface(),
                Theme.border()
        );
        bar.setBorder(new EmptyBorder(14, 20, 14, 20));

        statusLabel.setFont(Theme.font(Font.PLAIN, 13));
        statusLabel.setForeground(Theme.textMuted());

        var buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        btnEdit = Theme.actionButton("Modifier", Theme.Symbol.EDIT, false);
        btnEdit.addActionListener(e -> {
            User selected = getSelectedUser();
            if (selected != null) {
                openEditDialog(selected);
            }
        });

        btnPromoteAdmin = new ModernButton(
                "Promouvoir Admin",
                Theme.symbol(Theme.Symbol.INSURANCE, 16, Color.WHITE),
                Theme.accent(),
                Theme.primary(),
                Color.WHITE,
                Theme.accent(),
                12
        );
        btnPromoteAdmin.addActionListener(e -> {
            User selected = getSelectedUser();
            if (selected != null) {
                promoteToAdmin(selected);
            }
        });

        btnChangeRole = Theme.actionButton("Changer le rôle", Theme.Symbol.USERS, false);
        btnChangeRole.addActionListener(e -> {
            User selected = getSelectedUser();
            if (selected != null) {
                openChangeRoleDialog(selected);
            }
        });

        btnChangePassword = Theme.actionButton("Mot de passe", Theme.Symbol.PASSWORD, false);
        btnChangePassword.addActionListener(e -> {
            User selected = getSelectedUser();
            if (selected != null) {
                openChangePasswordDialog(selected);
            }
        });

        btnDelete = new ModernButton(
                "Supprimer",
                Theme.symbol(Theme.Symbol.DELETE, 16, Color.WHITE),
                Theme.ERROR,
                new Color(185, 28, 28),
                Color.WHITE,
                Theme.ERROR,
                12
        );
        btnDelete.addActionListener(e -> {
            User selected = getSelectedUser();
            if (selected != null) {
                deleteSelectedUser(selected);
            }
        });

        buttons.add(btnEdit);
        buttons.add(btnPromoteAdmin);
        buttons.add(btnChangeRole);
        buttons.add(btnChangePassword);
        buttons.add(btnDelete);

        bar.add(statusLabel, BorderLayout.CENTER);
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    private void updateActionButtons() {
        User selected = getSelectedUser();
        boolean hasSelection = selected != null;
        boolean isSelf = hasSelection && isCurrentUser(selected);

        btnEdit.setEnabled(hasSelection);
        btnChangeRole.setEnabled(hasSelection && !isSelf);
        btnChangePassword.setEnabled(hasSelection);
        btnDelete.setEnabled(hasSelection && !isSelf);

        if (hasSelection && selected.getRole() != Role.ADMIN) {
            btnPromoteAdmin.setVisible(true);
            btnPromoteAdmin.setEnabled(true);
        } else {
            btnPromoteAdmin.setVisible(false);
        }

        if (hasSelection) {
            String suffix = isSelf ? " (votre compte actuel)" : "";
            btnChangeRole.setText(selected.getRole() == Role.ADMIN ? "Rétrograder / Rôle" : "Changer le rôle");
            statusLabel.setForeground(Theme.textMuted());
            statusLabel.setText("Sélectionné : " + selected.getNom() + " [" + selected.getRole() + "]" + suffix);
        }
    }

    private User getSelectedUser() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return tableModel.getUserAt(modelRow);
    }

    private boolean isCurrentUser(User user) {
        return currentPrincipal != null
                && currentPrincipal.id() != null
                && currentPrincipal.id().equals(user.getId());
    }

    private Long currentAdminId() {
        return currentPrincipal == null ? null : currentPrincipal.id();
    }

    private Role selectedRoleFilter() {
        Object selected = roleFilterCombo.getSelectedItem();
        if (selected == null || ALL_ROLES_LABEL.equals(selected.toString())) {
            return null;
        }
        return Role.valueOf(selected.toString());
    }

    // ==================== DIALOGS & ACTIONS ====================

    private void openCreateDialog() {
        JTextField nomField = createStyledTextField("");
        JTextField emailField = createStyledTextField("");
        JPasswordField passField = createStyledPasswordField();
        JPasswordField confirmField = createStyledPasswordField();
        JComboBox<Role> roleCombo = new JComboBox<>(Role.values());
        JTextField specialiteField = createStyledTextField("");

        Runnable syncSpecialite = () -> {
            boolean isMedecin = roleCombo.getSelectedItem() == Role.MEDECIN;
            specialiteField.setEnabled(isMedecin);
            if (!isMedecin) {
                specialiteField.setText("");
            }
        };
        roleCombo.addActionListener(e -> syncSpecialite.run());
        syncSpecialite.run();

        JPanel form = buildFormGrid(
                new String[]{"Nom complet *", "Adresse email *", "Mot de passe *", "Confirmer le mot de passe *", "Rôle *", "Spécialité (Médecin)"},
                new Component[]{nomField, emailField, passField, confirmField, roleCombo, specialiteField}
        );

        showModalDialog("Nouvel utilisateur", form, "Créer le compte", dialog -> {
            String rawPass = new String(passField.getPassword());
            String confirmPass = new String(confirmField.getPassword());
            if (!rawPass.equals(confirmPass)) {
                Alert.error(dialog, "La confirmation du mot de passe ne correspond pas.");
                return;
            }
            Role role = (Role) roleCombo.getSelectedItem();
            String specialite = role == Role.MEDECIN ? specialiteField.getText() : null;
            try {
                User created = userController.creerUtilisateur(
                        new UserCreateDTO(nomField.getText(), emailField.getText(), rawPass, role, specialite)
                );
                dialog.dispose();
                onMutationSuccess("Utilisateur « " + created.getNom() + " » créé avec succès.");
            } catch (RuntimeException ex) {
                Alert.error(dialog, PanelSupport.messageOf(ex));
            }
        });
    }

    private void openEditDialog(User user) {
        JTextField nomField = createStyledTextField(user.getNom());
        JTextField emailField = createStyledTextField(user.getEmail());
        JComboBox<Role> roleCombo = new JComboBox<>(Role.values());
        roleCombo.setSelectedItem(user.getRole());
        if (isCurrentUser(user)) {
            roleCombo.setEnabled(false);
        }
        String currentSpec = (user instanceof Medecin medecin && medecin.getSpecialite() != null)
                ? medecin.getSpecialite()
                : "";
        JTextField specialiteField = createStyledTextField(currentSpec);

        Runnable syncSpecialite = () -> {
            boolean isMedecin = roleCombo.getSelectedItem() == Role.MEDECIN;
            specialiteField.setEnabled(isMedecin);
            if (!isMedecin) {
                specialiteField.setText("");
            }
        };
        roleCombo.addActionListener(e -> syncSpecialite.run());
        syncSpecialite.run();

        JPanel form = buildFormGrid(
                new String[]{"Nom complet *", "Adresse email *", "Rôle *", "Spécialité (Médecin)"},
                new Component[]{nomField, emailField, roleCombo, specialiteField}
        );

        showModalDialog("Modifier l'utilisateur #" + user.getId(), form, "Enregistrer", dialog -> {
            Role role = (Role) roleCombo.getSelectedItem();
            String specialite = role == Role.MEDECIN ? specialiteField.getText() : null;
            try {
                User updated = userController.modifierUtilisateur(
                        new UserUpdateDTO(user.getId(), nomField.getText(), emailField.getText(), role, specialite)
                );
                dialog.dispose();
                onMutationSuccess("Compte « " + updated.getNom() + " » mis à jour.");
            } catch (RuntimeException ex) {
                Alert.error(dialog, PanelSupport.messageOf(ex));
            }
        });
    }

    private void promoteToAdmin(User user) {
        boolean confirmed = Alert.confirm(
                this,
                "Voulez-vous promouvoir « " + user.getNom() + " » au rôle Administrateur ?\n"
                        + "Ce compte disposera de tous les droits d'administration."
        );
        if (!confirmed) {
            return;
        }
        try {
            User promoted = userController.changerRole(
                    new RoleChangeDTO(user.getId(), Role.ADMIN, null),
                    currentAdminId()
            );
            onMutationSuccess("« " + promoted.getNom() + " » a été promu Administrateur.");
        } catch (RuntimeException ex) {
            Alert.error(this, PanelSupport.messageOf(ex));
            showStatusError(PanelSupport.messageOf(ex));
        }
    }

    private void openChangeRoleDialog(User user) {
        JComboBox<Role> roleCombo = new JComboBox<>(Role.values());
        roleCombo.setSelectedItem(user.getRole());

        String currentSpec = (user instanceof Medecin medecin && medecin.getSpecialite() != null)
                ? medecin.getSpecialite()
                : "";
        JTextField specialiteField = createStyledTextField(currentSpec);

        Runnable syncSpecialite = () -> {
            boolean isMedecin = roleCombo.getSelectedItem() == Role.MEDECIN;
            specialiteField.setEnabled(isMedecin);
            if (!isMedecin) {
                specialiteField.setText("");
            }
        };
        roleCombo.addActionListener(e -> syncSpecialite.run());
        syncSpecialite.run();

        JLabel userInfo = new JLabel(user.getNom() + " (" + user.getEmail() + ")");
        userInfo.setFont(Theme.font(Font.BOLD, 13));
        userInfo.setForeground(Theme.text());

        JPanel form = buildFormGrid(
                new String[]{"Utilisateur", "Nouveau rôle *", "Spécialité (si Médecin)"},
                new Component[]{userInfo, roleCombo, specialiteField}
        );

        String title = user.getRole() == Role.ADMIN
                ? "Rétrograder / Changer le rôle"
                : "Promouvoir / Changer le rôle";

        showModalDialog(title, form, "Appliquer le rôle", dialog -> {
            Role newRole = (Role) roleCombo.getSelectedItem();
            String specialite = newRole == Role.MEDECIN ? specialiteField.getText() : null;
            try {
                User updated = userController.changerRole(
                        new RoleChangeDTO(user.getId(), newRole, specialite),
                        currentAdminId()
                );
                dialog.dispose();
                onMutationSuccess("Rôle de « " + updated.getNom() + " » changé en " + updated.getRole() + ".");
            } catch (RuntimeException ex) {
                Alert.error(dialog, PanelSupport.messageOf(ex));
            }
        });
    }

    private void openChangePasswordDialog(User user) {
        JPasswordField newPassField = createStyledPasswordField();
        JPasswordField confirmPassField = createStyledPasswordField();

        JLabel userInfo = new JLabel(user.getNom() + " (" + user.getEmail() + ")");
        userInfo.setFont(Theme.font(Font.BOLD, 13));
        userInfo.setForeground(Theme.text());

        JPanel form = buildFormGrid(
                new String[]{"Utilisateur", "Nouveau mot de passe *", "Confirmer le mot de passe *"},
                new Component[]{userInfo, newPassField, confirmPassField}
        );

        showModalDialog("Changer le mot de passe", form, "Mettre à jour", dialog -> {
            try {
                userController.changerMotDePasse(
                        new PasswordChangeDTO(
                                user.getId(),
                                new String(newPassField.getPassword()),
                                new String(confirmPassField.getPassword())
                        )
                );
                dialog.dispose();
                showStatusSuccess("Mot de passe de « " + user.getNom() + " » modifié et sécurisé (BCrypt).");
            } catch (RuntimeException ex) {
                Alert.error(dialog, PanelSupport.messageOf(ex));
            }
        });
    }

    private void deleteSelectedUser(User user) {
        boolean confirmed = Alert.confirm(
                this,
                "Supprimer définitivement le compte « " + user.getNom() + " » (" + user.getEmail() + ") ?\n"
                        + "Cette action est irréversible."
        );
        if (!confirmed) {
            return;
        }
        try {
            boolean deleted = userController.supprimerUtilisateur(user.getId(), currentAdminId());
            if (deleted) {
                onMutationSuccess("Compte « " + user.getNom() + " » supprimé.");
            } else {
                showStatusError("Le compte n'a pas pu être supprimé.");
            }
        } catch (RuntimeException ex) {
            Alert.error(this, PanelSupport.messageOf(ex));
            showStatusError(PanelSupport.messageOf(ex));
        }
    }

    private void onMutationSuccess(String message) {
        reloadUsers();
        showStatusSuccess(message);
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    // ==================== DIALOG & STYLE HELPERS ====================

    private void showModalDialog(
            String title,
            JPanel formContent,
            String confirmText,
            java.util.function.Consumer<JDialog> onConfirm) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        var root = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        root.setBackground(Theme.surface());
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        var titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.font(Font.BOLD, 18));
        titleLabel.setForeground(Theme.text());

        var footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        var cancelBtn = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        cancelBtn.addActionListener(e -> dialog.dispose());

        var saveBtn = Theme.actionButton(confirmText, Theme.Symbol.SAVE, true);
        saveBtn.addActionListener(e -> onConfirm.accept(dialog));

        footer.add(cancelBtn);
        footer.add(saveBtn);

        root.add(titleLabel, BorderLayout.NORTH);
        root.add(formContent, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(saveBtn);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(460, dialog.getPreferredSize().height));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private static JPanel buildFormGrid(String[] labels, Component[] fields) {
        var panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);

        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.0;
            var label = new JLabel(labels[i]);
            label.setFont(Theme.font(Font.BOLD, 13));
            label.setForeground(Theme.text());
            panel.add(label, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            panel.add(fields[i], gbc);
        }
        return panel;
    }

    private static JTextField createStyledTextField(String initialValue) {
        var field = new JTextField(initialValue == null ? "" : initialValue, 22);
        field.setFont(Theme.font(Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(260, 36));
        return field;
    }

    private static JPasswordField createStyledPasswordField() {
        var field = new JPasswordField(22);
        field.setFont(Theme.font(Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(260, 36));
        return field;
    }

    private void showStatusSuccess(String message) {
        statusLabel.setForeground(Theme.SUCCESS);
        statusLabel.setText(message);
    }

    private void showStatusError(String message) {
        statusLabel.setForeground(Theme.ERROR);
        statusLabel.setText(message);
    }

    private void showStatusInfo(String message) {
        statusLabel.setForeground(Theme.textMuted());
        statusLabel.setText(message);
    }

    private static final class UserCellRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
                JTable tbl,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            var comp = (JLabel) super.getTableCellRendererComponent(
                    tbl, value, isSelected, hasFocus, row, column
            );
            comp.setBorder(new EmptyBorder(0, 12, 0, 12));

            if (!isSelected) {
                comp.setBackground(row % 2 == 0 ? Theme.surface() : Theme.surfaceAlt());
                comp.setForeground(Theme.text());
            }

            if (column == UserTableModel.COL_ROLE && value != null) {
                String roleName = value.toString();
                comp.setFont(Theme.font(Font.BOLD, 12));
                if (Role.ADMIN.name().equals(roleName)) {
                    comp.setForeground(Theme.primary());
                } else if (Role.MEDECIN.name().equals(roleName)) {
                    comp.setForeground(Theme.SUCCESS);
                } else if (Role.SECRETAIRE.name().equals(roleName)) {
                    comp.setForeground(Theme.WARNING);
                }
            } else {
                comp.setFont(Theme.font(Font.PLAIN, 13));
            }

            return comp;
        }
    }
}
