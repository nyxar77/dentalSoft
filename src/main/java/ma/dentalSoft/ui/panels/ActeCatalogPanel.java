package ma.dentalSoft.ui.panels;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeDetailsDto;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.models.ActeTableModel;

/**
 * Première version fonctionnelle du catalogue des actes (CRUD Admin).
 * Destiné à être intégré dans InterfaceAdmin (Personne 1).
 */
public class ActeCatalogPanel extends JPanel {

    private final ActeController controller;
    private final ActeTableModel tableModel = new ActeTableModel();
    private final JTable table = new JTable(tableModel);

    private final JTextField txtCode = new JTextField(12);
    private final JTextField txtLibelle = new JTextField(20);
    private final JTextField txtDescription = new JTextField(24);
    private final JTextField txtPrix = new JTextField(10);
    private final JTextField txtDuree = new JTextField(6);
    private final JCheckBox chkActif = new JCheckBox("Actif", true);

    private Long selectedId;

    public ActeCatalogPanel(ActeController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.EAST);
        add(buildButtons(), BorderLayout.SOUTH);

        reload();
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Acte"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Code :"), c);
        c.gridx = 1; form.add(txtCode, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Libellé :"), c);
        c.gridx = 1; form.add(txtLibelle, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Description :"), c);
        c.gridx = 1; form.add(txtDescription, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Prix de base :"), c);
        c.gridx = 1; form.add(txtPrix, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Durée (min) :"), c);
        c.gridx = 1; form.add(txtDuree, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel(""), c);
        c.gridx = 1; form.add(chkActif, c);

        return form;
    }

    private JPanel buildButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRefresh = new JButton("Actualiser");
        JButton btnNew = new JButton("Nouveau");
        JButton btnSave = new JButton("Enregistrer");
        JButton btnDelete = new JButton("Supprimer");

        btnRefresh.addActionListener(e -> reload());
        btnNew.addActionListener(e -> clearForm());
        btnSave.addActionListener(e -> save());
        btnDelete.addActionListener(e -> deleteSelected());

        buttons.add(btnRefresh);
        buttons.add(btnNew);
        buttons.add(btnSave);
        buttons.add(btnDelete);
        return buttons;
    }

    public void reload() {
        try {
            tableModel.setRows(controller.listAll());
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private void onRowSelected() {
        ActeSummaryDto row = tableModel.getAt(table.getSelectedRow());
        if (row == null) {
            return;
        }
        try {
            ActeDetailsDto details = controller.getById(row.idActe());
            selectedId = details.idActe();
            txtCode.setText(details.code());
            txtLibelle.setText(details.libelle());
            txtDescription.setText(details.description() == null ? "" : details.description());
            txtPrix.setText(details.prixDeBase() == null ? "" : details.prixDeBase().toPlainString());
            txtDuree.setText(details.dureeEstimeeMin() == null ? "" : details.dureeEstimeeMin().toString());
            chkActif.setSelected(Boolean.TRUE.equals(details.actif()));
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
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
    }

    private void save() {
        try {
            String code = txtCode.getText().trim();
            String libelle = txtLibelle.getText().trim();
            String description = txtDescription.getText().trim();
            BigDecimal prix = parseDecimal(txtPrix.getText(), "prix de base");
            Integer duree = parseIntegerOptional(txtDuree.getText(), "durée");
            Boolean actif = chkActif.isSelected();

            if (selectedId == null) {
                controller.create(new ActeCreateRequest(code, libelle, description, prix, duree, actif));
            } else {
                controller.update(new ActeUpdateRequest(
                        selectedId, code, libelle, description, prix, duree, actif));
            }
            reload();
            clearForm();
        } catch (ServiceException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteSelected() {
        if (selectedId == null) {
            showError("Sélectionnez un acte à supprimer");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Supprimer l'acte sélectionné ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.delete(selectedId);
            reload();
            clearForm();
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private BigDecimal parseDecimal(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Le " + label + " est obligatoire");
        }
        try {
            return new BigDecimal(raw.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Le " + label + " est invalide");
        }
    }

    private Integer parseIntegerOptional(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("La " + label + " est invalide");
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
