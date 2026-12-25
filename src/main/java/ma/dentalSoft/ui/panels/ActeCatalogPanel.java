package ma.dentalSoft.ui.panels;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeDetailsDto;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.models.ActeTableModel;

/**
 * Catalogue des actes dentaires.
 * <ul>
 *   <li>Mode éditable (Admin) : création, modification, suppression avec confirmation.</li>
 *   <li>Mode lecture seule (autres rôles) : consultation et recherche uniquement.</li>
 * </ul>
 * Le tableau est rafraîchi automatiquement après chaque action.
 */
public class ActeCatalogPanel extends JPanel {

    private static final Color OK_COLOR = new Color(16, 185, 129);
    private static final Color KO_COLOR = new Color(220, 38, 38);

    private final transient ActeController controller;
    private final boolean editable;

    private final ActeTableModel tableModel = new ActeTableModel();
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<ActeTableModel> sorter = new TableRowSorter<>(tableModel);

    private final JTextField txtSearch = new JTextField(18);
    private final JTextField txtCode = new JTextField(12);
    private final JTextField txtLibelle = new JTextField(20);
    private final JTextField txtDescription = new JTextField(24);
    private final JTextField txtPrix = new JTextField(10);
    private final JTextField txtDuree = new JTextField(6);
    private final JCheckBox chkActif = new JCheckBox("Actif", true);

    private final JButton btnNew = new JButton("Nouveau");
    private final JButton btnSave = new JButton("Enregistrer");
    private final JButton btnDelete = new JButton("Supprimer");
    private final JLabel lblStatus = new JLabel(" ");
    private final JLabel lblCount = new JLabel(" ");

    private Long selectedId;

    /** Catalogue éditable (usage Admin). */
    public ActeCatalogPanel(ActeController controller) {
        this(controller, true);
    }

    public ActeCatalogPanel(ActeController controller, boolean editable) {
        this.controller = controller;
        this.editable = editable;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setOpaque(false);

        configureTable();
        add(buildCenter(), BorderLayout.CENTER);
        if (editable) {
            add(buildForm(), BorderLayout.EAST);
        }
        add(buildBottomBar(), BorderLayout.SOUTH);

        reload();
        updateButtons();
    }

    // ------------------------------------------------------------------ UI

    private void configureTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(sorter);
        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(0).setMaxWidth(75);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(70);
        PanelSupport.installMoneyRenderer(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
            }
        });

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(6, 6));
        center.setOpaque(false);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        searchBar.setOpaque(false);
        searchBar.add(new JLabel("Rechercher :"));
        searchBar.add(txtSearch);
        searchBar.add(lblCount);

        center.add(searchBar, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        return center;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createTitledBorder("Acte"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        addRow(form, c, 0, "Code * :", txtCode);
        addRow(form, c, 1, "Libellé * :", txtLibelle);
        addRow(form, c, 2, "Description :", txtDescription);
        addRow(form, c, 3, "Prix de base (MAD) * :", txtPrix);
        addRow(form, c, 4, "Durée (min) :", txtDuree);
        c.gridx = 1;
        c.gridy = 5;
        form.add(chkActif, c);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(form, BorderLayout.NORTH);
        return wrapper;
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        form.add(field, c);
    }

    private JPanel buildBottomBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        JButton btnRefresh = new JButton("Actualiser");
        btnRefresh.addActionListener(e -> {
            reload();
            setStatus("Catalogue actualisé", true);
        });
        buttons.add(btnRefresh);

        if (editable) {
            btnNew.addActionListener(e -> clearForm());
            btnSave.addActionListener(e -> save());
            btnDelete.addActionListener(e -> deleteSelected());
            buttons.add(btnNew);
            buttons.add(btnSave);
            buttons.add(btnDelete);
        }

        bar.add(buttons, BorderLayout.WEST);
        bar.add(lblStatus, BorderLayout.CENTER);
        return bar;
    }

    // ------------------------------------------------------------- Actions

    /** Recharge la liste depuis le service en conservant la sélection si possible. */
    public void reload() {
        Long keep = selectedId;
        try {
            tableModel.setRows(controller.listAll());
            updateCount();
            if (keep != null) {
                reselect(keep);
            }
        } catch (RuntimeException ex) {
            PanelSupport.showError(this, PanelSupport.messageOf(ex));
        }
    }

    private void reselect(Long idActe) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            ActeSummaryDto row = tableModel.getAt(i);
            if (row != null && idActe.equals(row.idActe())) {
                int view = table.convertRowIndexToView(i);
                if (view >= 0) {
                    table.setRowSelectionInterval(view, view);
                }
                return;
            }
        }
    }

    private void applyFilter() {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            // colonnes Code (1) et Libellé (2)
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(query), 1, 2));
        }
        updateCount();
    }

    private void updateCount() {
        lblCount.setText(table.getRowCount() + " acte(s)");
    }

    private void onRowSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            updateButtons();
            return;
        }
        ActeSummaryDto row = tableModel.getAt(table.convertRowIndexToModel(viewRow));
        if (row == null) {
            return;
        }
        try {
            ActeDetailsDto d = controller.getById(row.idActe());
            selectedId = d.idActe();
            txtCode.setText(nullToEmpty(d.code()));
            txtLibelle.setText(nullToEmpty(d.libelle()));
            txtDescription.setText(nullToEmpty(d.description()));
            txtPrix.setText(d.prixDeBase() == null ? "" : d.prixDeBase().toPlainString());
            txtDuree.setText(d.dureeEstimeeMin() == null ? "" : d.dureeEstimeeMin().toString());
            chkActif.setSelected(Boolean.TRUE.equals(d.actif()));
        } catch (RuntimeException ex) {
            PanelSupport.showError(this, PanelSupport.messageOf(ex));
        }
        updateButtons();
    }

    private void clearForm() {
        selectedId = null;
        table.clearSelection();
        txtCode.setText("");
        txtLibelle.setText("");
        txtDescription.setText("");
        txtPrix.setText("");
        txtDuree.setText("");
        chkActif.setSelected(true);
        txtCode.requestFocusInWindow();
        updateButtons();
    }

    private void save() {
        try {
            String code = txtCode.getText().trim();
            String libelle = txtLibelle.getText().trim();
            if (code.isEmpty()) {
                throw new IllegalArgumentException("Le code de l'acte est obligatoire");
            }
            if (libelle.isEmpty()) {
                throw new IllegalArgumentException("Le libellé de l'acte est obligatoire");
            }
            String description = txtDescription.getText().trim();
            if (description.isEmpty()) {
                description = null;
            }
            BigDecimal prix = PanelSupport.parseDecimalRequired(txtPrix.getText(), "prix de base");
            Integer duree = PanelSupport.parseIntegerOptional(txtDuree.getText(), "durée");
            Boolean actif = chkActif.isSelected();

            boolean creation = selectedId == null;
            if (creation) {
                controller.create(new ActeCreateRequest(code, libelle, description, prix, duree, actif));
            } else {
                controller.update(new ActeUpdateRequest(
                        selectedId, code, libelle, description, prix, duree, actif));
            }
            selectedId = null;
            reload();
            clearForm();
            setStatus(creation ? "Acte « " + code + " » créé" : "Acte « " + code + " » mis à jour", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void deleteSelected() {
        if (selectedId == null) {
            PanelSupport.showWarning(this, "Sélectionnez un acte à supprimer");
            return;
        }
        String code = txtCode.getText().trim();
        if (!PanelSupport.confirm(this,
                "Supprimer définitivement l'acte « " + code + " » ?\n"
                        + "S'il est déjà utilisé dans des consultations, préférez le désactiver.",
                "Confirmer la suppression")) {
            return;
        }
        try {
            boolean deleted = controller.delete(selectedId);
            if (!deleted) {
                throw new IllegalArgumentException("La suppression de l'acte a échoué");
            }
            selectedId = null;
            reload();
            clearForm();
            setStatus("Acte « " + code + " » supprimé", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    // --------------------------------------------------------------- Etat

    private void updateButtons() {
        if (!editable) {
            return;
        }
        boolean hasSelection = selectedId != null;
        btnDelete.setEnabled(hasSelection);
        btnSave.setText(hasSelection ? "Mettre à jour" : "Enregistrer");
    }

    private void showFailure(RuntimeException ex) {
        String message = PanelSupport.messageOf(ex);
        setStatus(message, false);
        PanelSupport.showError(this, message);
    }

    private void setStatus(String message, boolean success) {
        lblStatus.setForeground(success ? OK_COLOR : KO_COLOR);
        lblStatus.setText(message);
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
