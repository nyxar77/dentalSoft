package ma.dentalSoft.ui.panels;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.LigneConsultationDto;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.RdvDisponibleDto;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.models.LigneConsultationTableModel;
import ma.dentalSoft.ui.models.RdvDisponibleTableModel;

/**
 * Panneau Consultation :
 * - liste des RDV disponibles → démarrer depuis un RDV
 * - ou démarrer sans RDV
 * - lignes d'actes, clôture (RDV → TERMINE), annulation
 */
public class ConsultationPanel extends JPanel {

    private final ConsultationController consultationController;
    private final ActeController acteController;

    private final JTextField txtIdPatient = new JTextField(8);
    private final JTextField txtIdMedecin = new JTextField(8);
    private final JTextArea txtNote = new JTextArea(3, 30);
    private final JLabel lblStatut = new JLabel("—");
    private final JLabel lblIdConsultation = new JLabel("—");
    private final JLabel lblIdRdv = new JLabel("—");
    private final JLabel lblMontant = new JLabel("0.00");

    private final JComboBox<ActeSummaryDto> cmbActes = new JComboBox<>();
    private final JTextField txtNumDent = new JTextField(4);
    private final JTextField txtQuantite = new JTextField("1", 4);
    private final JTextField txtPrixPatient = new JTextField(8);

    private final LigneConsultationTableModel ligneModel = new LigneConsultationTableModel();
    private final JTable tableLignes = new JTable(ligneModel);

    private final RdvDisponibleTableModel rdvModel = new RdvDisponibleTableModel();
    private final JTable tableRdv = new JTable(rdvModel);

    private Long currentConsultationId;
    private Long selectedRdvId;

    public ConsultationPanel(ConsultationController consultationController, ActeController acteController) {
        this.consultationController = consultationController;
        this.acteController = acteController;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                buildRdvPanel(),
                buildConsultationArea());
        split.setResizeWeight(0.35);
        add(split, BorderLayout.CENTER);

        reloadActes();
        reloadRdvList();
    }

    private JPanel buildRdvPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Rendez-vous disponibles (démarrer une consultation)"));

        tableRdv.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableRdv.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                RdvDisponibleDto rdv = rdvModel.getAt(tableRdv.getSelectedRow());
                if (rdv != null) {
                    selectedRdvId = rdv.idRdv();
                    if (rdv.idPatient() != null) {
                        txtIdPatient.setText(String.valueOf(rdv.idPatient()));
                    }
                    if (rdv.idMedecin() != null) {
                        txtIdMedecin.setText(String.valueOf(rdv.idMedecin()));
                    }
                    lblIdRdv.setText(String.valueOf(rdv.idRdv()));
                }
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRefresh = new JButton("Actualiser RDV");
        JButton btnStartFromRdv = new JButton("Démarrer depuis ce RDV");
        btnRefresh.addActionListener(e -> reloadRdvList());
        btnStartFromRdv.addActionListener(e -> startFromSelectedRdv());
        buttons.add(btnRefresh);
        buttons.add(btnStartFromRdv);

        panel.add(new JScrollPane(tableRdv), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildConsultationArea() {
        JPanel area = new JPanel(new BorderLayout(8, 8));
        area.add(buildHeader(), BorderLayout.NORTH);
        area.add(new JScrollPane(tableLignes), BorderLayout.CENTER);
        area.add(buildLigneForm(), BorderLayout.EAST);
        area.add(buildActions(), BorderLayout.SOUTH);
        return area;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new GridBagLayout());
        header.setBorder(BorderFactory.createTitledBorder("Consultation en cours"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; header.add(new JLabel("ID Patient :"), c);
        c.gridx = 1; header.add(txtIdPatient, c);
        c.gridx = 2; header.add(new JLabel("ID Médecin :"), c);
        c.gridx = 3; header.add(txtIdMedecin, c);

        c.gridx = 0; c.gridy = 1; header.add(new JLabel("ID Consultation :"), c);
        c.gridx = 1; header.add(lblIdConsultation, c);
        c.gridx = 2; header.add(new JLabel("ID RDV :"), c);
        c.gridx = 3; header.add(lblIdRdv, c);

        c.gridx = 0; c.gridy = 2; header.add(new JLabel("Statut :"), c);
        c.gridx = 1; header.add(lblStatut, c);
        c.gridx = 2; header.add(new JLabel("Montant :"), c);
        c.gridx = 3; header.add(lblMontant, c);

        c.gridx = 0; c.gridy = 3; header.add(new JLabel("Note médecin :"), c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL;
        txtNote.setLineWrap(true);
        header.add(new JScrollPane(txtNote), c);

        return header;
    }

    private JPanel buildLigneForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Ligne d'acte"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Acte :"), c);
        c.gridx = 1; form.add(cmbActes, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Dent (FDI) :"), c);
        c.gridx = 1; form.add(txtNumDent, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Quantité :"), c);
        c.gridx = 1; form.add(txtQuantite, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Prix patient :"), c);
        c.gridx = 1; form.add(txtPrixPatient, c);
        row++;
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        JButton btnAdd = new JButton("Ajouter la ligne");
        btnAdd.addActionListener(e -> addLigne());
        form.add(btnAdd, c);
        row++;
        c.gridy = row;
        JButton btnRemove = new JButton("Supprimer la ligne");
        btnRemove.addActionListener(e -> removeSelectedLigne());
        form.add(btnRemove, c);

        cmbActes.addActionListener(e -> {
            Object selected = cmbActes.getSelectedItem();
            if (selected instanceof ActeSummaryDto a
                    && a.prixDeBase() != null
                    && txtPrixPatient.getText().isBlank()) {
                txtPrixPatient.setText(a.prixDeBase().toPlainString());
            }
        });

        cmbActes.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel();
            if (value instanceof ActeSummaryDto) {
                ActeSummaryDto a = (ActeSummaryDto) value;
                label.setText(a.code() + " — " + a.libelle() + " (" + a.prixDeBase() + ")");
            }
            if (isSelected) {
                label.setOpaque(true);
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            }
            return label;
        });

        return form;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnStartLibre = new JButton("Démarrer sans RDV");
        JButton btnTerminer = new JButton("Clôturer");
        JButton btnAnnuler = new JButton("Annuler");
        JButton btnRefreshActes = new JButton("Recharger actes");

        btnStartLibre.addActionListener(e -> startWithoutRdv());
        btnTerminer.addActionListener(e -> terminer());
        btnAnnuler.addActionListener(e -> annuler());
        btnRefreshActes.addActionListener(e -> reloadActes());

        actions.add(btnStartLibre);
        actions.add(btnTerminer);
        actions.add(btnAnnuler);
        actions.add(btnRefreshActes);
        return actions;
    }

    private void reloadRdvList() {
        try {
            Long idMedecin = parseLongOptional(txtIdMedecin.getText());
            List<RdvDisponibleDto> list = consultationController.listRdvDisponibles(idMedecin);
            rdvModel.setRows(list);
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private void reloadActes() {
        try {
            cmbActes.removeAllItems();
            List<ActeSummaryDto> actifs = acteController.listActifs();
            for (ActeSummaryDto a : actifs) {
                cmbActes.addItem(a);
            }
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private void startFromSelectedRdv() {
        RdvDisponibleDto rdv = rdvModel.getAt(tableRdv.getSelectedRow());
        if (rdv == null) {
            showError("Sélectionnez un rendez-vous dans la liste");
            return;
        }
        try {
            String note = txtNote.getText().trim();
            ConsultationDetailsDto started = consultationController.start(
                    new ConsultationStartRequest(
                            rdv.idRdv(),
                            rdv.idPatient(),
                            rdv.idMedecin(),
                            note.isEmpty() ? null : note));
            bindConsultation(started);
            reloadRdvList();
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private void startWithoutRdv() {
        try {
            Long idPatient = parseLongRequired(txtIdPatient.getText(), "patient");
            Long idMedecin = parseLongRequired(txtIdMedecin.getText(), "médecin");
            String note = txtNote.getText().trim();

            ConsultationDetailsDto started = consultationController.start(
                    new ConsultationStartRequest(null, idPatient, idMedecin, note.isEmpty() ? null : note));
            bindConsultation(started);
        } catch (ServiceException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void addLigne() {
        if (currentConsultationId == null) {
            showError("Démarrez d'abord une consultation");
            return;
        }
        try {
            ActeSummaryDto acte = (ActeSummaryDto) cmbActes.getSelectedItem();
            if (acte == null) {
                throw new IllegalArgumentException("Sélectionnez un acte");
            }
            Integer numDent = parseIntegerOptional(txtNumDent.getText(), "numéro de dent");
            Integer quantite = parseIntegerOptional(txtQuantite.getText(), "quantité");
            BigDecimal prix = parseDecimalOptional(txtPrixPatient.getText(), "prix patient");

            ConsultationDetailsDto updated = consultationController.addLigne(
                    currentConsultationId,
                    new LigneConsultationRequest(acte.idActe(), numDent, prix, quantite));
            bindConsultation(updated);
            txtNumDent.setText("");
            txtQuantite.setText("1");
            txtPrixPatient.setText("");
        } catch (ServiceException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void removeSelectedLigne() {
        if (currentConsultationId == null) {
            showError("Aucune consultation en cours");
            return;
        }
        LigneConsultationDto ligne = ligneModel.getAt(tableLignes.getSelectedRow());
        if (ligne == null) {
            showError("Sélectionnez une ligne à supprimer");
            return;
        }
        try {
            ConsultationDetailsDto updated =
                    consultationController.removeLigne(currentConsultationId, ligne.idLigne());
            bindConsultation(updated);
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private void terminer() {
        if (currentConsultationId == null) {
            showError("Aucune consultation en cours");
            return;
        }
        try {
            bindConsultation(consultationController.terminer(currentConsultationId));
            reloadRdvList();
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private void annuler() {
        if (currentConsultationId == null) {
            showError("Aucune consultation en cours");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Annuler cette consultation ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            bindConsultation(consultationController.annuler(currentConsultationId));
            reloadRdvList();
        } catch (ServiceException ex) {
            showError(ex.getMessage());
        }
    }

    private void bindConsultation(ConsultationDetailsDto details) {
        currentConsultationId = details.idConsultation();
        selectedRdvId = details.idRdv();
        lblIdConsultation.setText(String.valueOf(details.idConsultation()));
        lblIdRdv.setText(details.idRdv() == null ? "—" : String.valueOf(details.idRdv()));
        lblStatut.setText(details.statut() == null ? "—" : details.statut().name());
        lblMontant.setText(details.montantTotal() == null ? "0.00" : details.montantTotal().toPlainString());
        if (details.idPatient() != null) {
            txtIdPatient.setText(String.valueOf(details.idPatient()));
        }
        if (details.idMedecin() != null) {
            txtIdMedecin.setText(String.valueOf(details.idMedecin()));
        }
        if (details.noteMedecin() != null) {
            txtNote.setText(details.noteMedecin());
        }
        ligneModel.setRows(details.lignes());
    }

    private Long parseLongRequired(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("L'identifiant du " + label + " est obligatoire");
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("L'identifiant du " + label + " est invalide");
        }
    }

    private Long parseLongOptional(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseIntegerOptional(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Le champ " + label + " est invalide");
        }
    }

    private BigDecimal parseDecimalOptional(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Le champ " + label + " est invalide");
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
