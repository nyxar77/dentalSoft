package ma.dentalSoft.ui.panels;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationDto;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.RdvDisponibleDto;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.models.ConsultationSummaryTableModel;
import ma.dentalSoft.ui.models.LigneConsultationTableModel;
import ma.dentalSoft.ui.models.RdvDisponibleTableModel;

/**
 * Panneau Consultation (Médecin).
 * <ul>
 *   <li>Démarrer depuis un RDV disponible ou sans RDV.</li>
 *   <li>Saisir la note, ajouter / supprimer des lignes d'actes (dent FDI, quantité, prix).</li>
 *   <li>Clôturer (RDV lié → TERMINE) ou annuler, toujours après confirmation.</li>
 *   <li>Ouvrir une consultation existante : clôturée ou annulée = lecture seule.</li>
 * </ul>
 * Les boutons sont activés / désactivés selon le statut ; le total est la somme de prixPatient × quantité.
 */
public class ConsultationPanel extends JPanel {

    private static final Color OK_COLOR = new Color(16, 185, 129);
    private static final Color KO_COLOR = new Color(220, 38, 38);
    private static final Color WARN_COLOR = new Color(245, 158, 11);
    private static final String FILTER_ALL = "Tous les statuts";

    private final transient ConsultationController consultationController;
    private final transient ActeController acteController;

    // En-tête consultation
    private final JTextField txtIdPatient = new JTextField(8);
    private final JTextField txtIdMedecin = new JTextField(8);
    private final JTextArea txtNote = new JTextArea(3, 30);
    private final JLabel lblIdConsultation = new JLabel("—");
    private final JLabel lblIdRdv = new JLabel("—");
    private final JLabel lblStatut = new JLabel("Aucune consultation");
    private final JLabel lblTotal = new JLabel(PanelSupport.formatMoney(BigDecimal.ZERO));
    private final JLabel lblMessage = new JLabel(" ");

    // Formulaire de ligne
    private final JComboBox<ActeSummaryDto> cmbActes = new JComboBox<>();
    private final JTextField txtNumDent = new JTextField(4);
    private final JTextField txtQuantite = new JTextField("1", 4);
    private final JTextField txtPrixPatient = new JTextField(8);
    private final JButton btnAddLigne = new JButton("Ajouter la ligne");
    private final JButton btnRemoveLigne = new JButton("Supprimer la ligne");

    // Actions
    private final JButton btnStartLibre = new JButton("Démarrer sans RDV");
    private final JButton btnSaveNote = new JButton("Enregistrer la note");
    private final JButton btnTerminer = new JButton("Clôturer");
    private final JButton btnAnnuler = new JButton("Annuler la consultation");
    private final JButton btnNouvelle = new JButton("Nouvelle consultation");
    private final JButton btnStartFromRdv = new JButton("Démarrer depuis ce RDV");

    // Tables
    private final LigneConsultationTableModel ligneModel = new LigneConsultationTableModel();
    private final JTable tableLignes = new JTable(ligneModel);
    private final RdvDisponibleTableModel rdvModel = new RdvDisponibleTableModel();
    private final JTable tableRdv = new JTable(rdvModel);
    private final ConsultationSummaryTableModel historyModel = new ConsultationSummaryTableModel();
    private final JTable tableHistory = new JTable(historyModel);
    private final JComboBox<Object> cmbFiltreStatut = new JComboBox<>();

    /** null = aucune consultation chargée. */
    private ConsultationDetailsDto current;

    /** Médecin connecté ; null = saisie libre de l'identifiant. */
    private final Long idMedecinConnecte;

    public ConsultationPanel(ConsultationController consultationController, ActeController acteController) {
        this(consultationController, acteController, null);
    }

    public ConsultationPanel(ConsultationController consultationController, ActeController acteController,
                             Long idMedecinConnecte) {
        this.idMedecinConnecte = idMedecinConnecte;
        prefillMedecin();
        this.consultationController = consultationController;
        this.acteController = acteController;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setOpaque(false);

        configureTables();

        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT, buildTopTabs(), buildConsultationArea());
        split.setResizeWeight(0.33);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);

        wireActions();
        reloadActes();
        reloadRdvList();
        reloadHistory();
        applyState();
    }

    // ------------------------------------------------------------------ UI

    private void configureTables() {
        for (JTable t : List.of(tableRdv, tableHistory, tableLignes)) {
            t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            t.setRowHeight(26);
            t.setFillsViewportHeight(true);
            PanelSupport.installMoneyRenderer(t);
        }
        for (var item : new Object[]{FILTER_ALL, StatutConsultation.EN_COURS,
                StatutConsultation.TERMINEE, StatutConsultation.ANNULEE}) {
            cmbFiltreStatut.addItem(item);
        }
        cmbActes.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof ActeSummaryDto a) {
                    setText(a.code() + " — " + a.libelle() + " (" + PanelSupport.formatMoney(a.prixDeBase()) + ")");
                }
                return this;
            }
        });
    }

    private JTabbedPane buildTopTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Rendez-vous disponibles", buildRdvPanel());
        tabs.addTab("Historique des consultations", buildHistoryPanel());
        return tabs;
    }

    private JPanel buildRdvPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setOpaque(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.setOpaque(false);
        JButton btnRefresh = new JButton("Actualiser RDV");
        btnRefresh.addActionListener(e -> reloadRdvList());
        buttons.add(btnRefresh);
        buttons.add(btnStartFromRdv);

        panel.add(new JScrollPane(tableRdv), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setOpaque(false);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.setOpaque(false);
        JButton btnRefresh = new JButton("Actualiser");
        JButton btnOpen = new JButton("Ouvrir");
        filters.add(new JLabel("Statut :"));
        filters.add(cmbFiltreStatut);
        filters.add(new JLabel("(médecin : champ ID Médecin ci-dessous, si renseigné)"));
        filters.add(btnRefresh);
        filters.add(btnOpen);

        cmbFiltreStatut.addActionListener(e -> reloadHistory());
        btnRefresh.addActionListener(e -> reloadHistory());
        btnOpen.addActionListener(e -> openSelectedFromHistory());
        tableHistory.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelectedFromHistory();
                }
            }
        });

        panel.add(filters, BorderLayout.NORTH);
        panel.add(new JScrollPane(tableHistory), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildConsultationArea() {
        JPanel area = new JPanel(new BorderLayout(8, 8));
        area.setOpaque(false);
        area.add(buildHeader(), BorderLayout.NORTH);

        tableLignes.setRowHeight(32);
        JScrollPane lignesScroll = new JScrollPane(tableLignes);
        lignesScroll.setMinimumSize(new Dimension(380, 140));
        JSplitPane lignesSplit = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                lignesScroll,
                buildLigneForm()
        );
        lignesSplit.setResizeWeight(0.62);
        lignesSplit.setBorder(null);
        lignesSplit.setOpaque(false);

        area.add(lignesSplit, BorderLayout.CENTER);
        area.add(buildBottom(), BorderLayout.SOUTH);
        return area;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new GridBagLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createTitledBorder("Consultation"));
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

        lblStatut.setFont(lblStatut.getFont().deriveFont(Font.BOLD));
        lblTotal.setFont(lblTotal.getFont().deriveFont(Font.BOLD, lblTotal.getFont().getSize2D() + 2f));
        c.gridx = 0; c.gridy = 2; header.add(new JLabel("Statut :"), c);
        c.gridx = 1; header.add(lblStatut, c);
        c.gridx = 2; header.add(new JLabel("Total :"), c);
        c.gridx = 3; header.add(lblTotal, c);

        txtNote.setLineWrap(true);
        txtNote.setWrapStyleWord(true);
        c.gridx = 0; c.gridy = 3; header.add(new JLabel("Note médecin :"), c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        header.add(new JScrollPane(txtNote), c);
        return header;
    }

    private JPanel buildLigneForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createTitledBorder("Ligne d'acte"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        cmbActes.setPreferredSize(new Dimension(240, 32));
        int row = 0;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Acte :"), c);
        c.gridx = 1; c.weightx = 1.0; form.add(cmbActes, c);
        c.weightx = 0.0;
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Dent (FDI 11–48) :"), c);
        c.gridx = 1; form.add(txtNumDent, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Quantité :"), c);
        c.gridx = 1; form.add(txtQuantite, c);
        row++;
        c.gridx = 0; c.gridy = row; form.add(new JLabel("Prix patient :"), c);
        c.gridx = 1; form.add(txtPrixPatient, c);
        row++;
        c.gridx = 0; c.gridy = row; c.gridwidth = 2; form.add(btnAddLigne, c);
        row++;
        c.gridy = row; form.add(btnRemoveLigne, c);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(form, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel buildBottom() {
        JPanel bottom = new JPanel(new BorderLayout(4, 4));
        bottom.setOpaque(false);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        JButton btnReloadActes = new JButton("Recharger actes");
        btnReloadActes.addActionListener(e -> reloadActes());
        actions.add(btnStartLibre);
        actions.add(btnSaveNote);
        actions.add(btnTerminer);
        actions.add(btnAnnuler);
        actions.add(btnNouvelle);
        actions.add(btnReloadActes);

        bottom.add(actions, BorderLayout.NORTH);
        bottom.add(lblMessage, BorderLayout.SOUTH);
        return bottom;
    }

    private void wireActions() {
        tableRdv.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRdvSelected();
            }
        });
        cmbActes.addActionListener(e -> {
            if (cmbActes.getSelectedItem() instanceof ActeSummaryDto a && a.prixDeBase() != null) {
                txtPrixPatient.setText(a.prixDeBase().toPlainString());
            }
        });

        btnStartFromRdv.addActionListener(e -> startFromSelectedRdv());
        btnStartLibre.addActionListener(e -> startWithoutRdv());
        btnSaveNote.addActionListener(e -> saveNote());
        btnAddLigne.addActionListener(e -> addLigne());
        btnRemoveLigne.addActionListener(e -> removeSelectedLigne());
        btnTerminer.addActionListener(e -> terminer());
        btnAnnuler.addActionListener(e -> annuler());
        btnNouvelle.addActionListener(e -> resetForNew());
        tableLignes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                applyState();
            }
        });
    }

    // ------------------------------------------------------- Chargements

    private void reloadRdvList() {
        try {
            rdvModel.setRows(consultationController.listRdvDisponibles(
                    PanelSupport.parseLongOptional(txtIdMedecin.getText())));
            applyState();
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void reloadHistory() {
        try {
            Long idMedecin = PanelSupport.parseLongOptional(txtIdMedecin.getText());
            Object filtre = cmbFiltreStatut.getSelectedItem();
            List<ConsultationSummaryDto> rows;
            if (filtre instanceof StatutConsultation statut) {
                rows = consultationController.listByStatut(statut);
                if (idMedecin != null) {
                    rows = rows.stream().filter(c -> idMedecin.equals(c.idMedecin())).toList();
                }
            } else if (idMedecin != null) {
                rows = consultationController.listByMedecin(idMedecin);
            } else {
                rows = new java.util.ArrayList<>();
                for (StatutConsultation s : StatutConsultation.values()) {
                    rows.addAll(consultationController.listByStatut(s));
                }
                rows.sort(java.util.Comparator.comparing(
                        ConsultationSummaryDto::idConsultation,
                        java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
            }
            historyModel.setRows(rows);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void reloadActes() {
        try {
            Object previous = cmbActes.getSelectedItem();
            cmbActes.removeAllItems();
            for (ActeSummaryDto a : acteController.listActifs()) {
                cmbActes.addItem(a);
            }
            if (previous instanceof ActeSummaryDto p) {
                for (int i = 0; i < cmbActes.getItemCount(); i++) {
                    if (p.idActe().equals(cmbActes.getItemAt(i).idActe())) {
                        cmbActes.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    /** Rafraîchit toutes les listes après une action sur une consultation. */
    private void refreshLists() {
        reloadRdvList();
        reloadHistory();
    }

    // ---------------------------------------------------------- Démarrage

    private void onRdvSelected() {
        RdvDisponibleDto rdv = rdvModel.getAt(tableRdv.getSelectedRow());
        if (rdv == null || current != null) {
            return;
        }
        if (rdv.idPatient() != null) {
            txtIdPatient.setText(String.valueOf(rdv.idPatient()));
        }
        if (rdv.idMedecin() != null) {
            txtIdMedecin.setText(String.valueOf(rdv.idMedecin()));
        }
        lblIdRdv.setText(String.valueOf(rdv.idRdv()));
        applyState();
    }

    private void startFromSelectedRdv() {
        RdvDisponibleDto rdv = rdvModel.getAt(tableRdv.getSelectedRow());
        if (rdv == null) {
            PanelSupport.showWarning(this, "Sélectionnez un rendez-vous dans la liste");
            return;
        }
        try {
            ConsultationDetailsDto started = consultationController.startFromRdv(
                    new ma.dentalSoft.dto.ConsultationStartRequest(
                            rdv.idRdv(), rdv.idPatient(), rdv.idMedecin(), currentNoteOrNull()));
            bind(started);
            refreshLists();
            setMessage("Consultation #" + started.idConsultation() + " démarrée depuis le RDV #" + rdv.idRdv(), true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void startWithoutRdv() {
        try {
            Long idPatient = PanelSupport.parseLongRequired(txtIdPatient.getText(), "patient");
            Long idMedecin = PanelSupport.parseLongRequired(txtIdMedecin.getText(), "médecin");
            ConsultationDetailsDto started =
                    consultationController.startWithoutRdv(idPatient, idMedecin, currentNoteOrNull());
            bind(started);
            refreshLists();
            setMessage("Consultation #" + started.idConsultation() + " démarrée sans RDV", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void openSelectedFromHistory() {
        ConsultationSummaryDto row = historyModel.getAt(tableHistory.getSelectedRow());
        if (row == null) {
            PanelSupport.showWarning(this, "Sélectionnez une consultation dans l'historique");
            return;
        }
        try {
            bind(consultationController.getById(row.idConsultation()));
            setMessage("Consultation #" + row.idConsultation() + " chargée", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void prefillMedecin() {
        txtIdMedecin.setText(idMedecinConnecte == null ? "" : String.valueOf(idMedecinConnecte));
    }

    private void resetForNew() {
        current = null;
        txtIdPatient.setText("");
        prefillMedecin();
        txtNote.setText("");
        lblIdConsultation.setText("—");
        lblIdRdv.setText("—");
        lblTotal.setText(PanelSupport.formatMoney(BigDecimal.ZERO));
        ligneModel.setRows(List.of());
        tableRdv.clearSelection();
        clearLigneForm();
        setMessage(" ", true);
        applyState();
    }

    // -------------------------------------------------------------- Lignes

    private void addLigne() {
        if (!isEnCours()) {
            PanelSupport.showWarning(this, "Démarrez d'abord une consultation en cours");
            return;
        }
        try {
            ActeSummaryDto acte = (ActeSummaryDto) cmbActes.getSelectedItem();
            if (acte == null) {
                throw new IllegalArgumentException("Sélectionnez un acte");
            }
            Integer numDent = PanelSupport.parseIntegerOptional(txtNumDent.getText(), "numéro de dent");
            Integer quantite = PanelSupport.parseIntegerOptional(txtQuantite.getText(), "quantité");
            BigDecimal prix = PanelSupport.parseDecimalOptional(txtPrixPatient.getText(), "prix patient");

            ConsultationDetailsDto updated = consultationController.addLigne(
                    current.idConsultation(),
                    new LigneConsultationRequest(acte.idActe(), numDent, prix, quantite));
            bind(updated);
            clearLigneForm();
            refreshLists();
            setMessage("Ligne « " + acte.code() + " » ajoutée", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void removeSelectedLigne() {
        if (!isEnCours()) {
            return;
        }
        LigneConsultationDto ligne = ligneModel.getAt(tableLignes.getSelectedRow());
        if (ligne == null) {
            PanelSupport.showWarning(this, "Sélectionnez une ligne à supprimer");
            return;
        }
        if (!PanelSupport.confirm(this,
                "Supprimer la ligne « " + ligne.codeActe() + " » de la consultation ?",
                "Confirmer la suppression")) {
            return;
        }
        try {
            bind(consultationController.removeLigne(current.idConsultation(), ligne.idLigne()));
            refreshLists();
            setMessage("Ligne supprimée", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void clearLigneForm() {
        txtNumDent.setText("");
        txtQuantite.setText("1");
        if (cmbActes.getSelectedItem() instanceof ActeSummaryDto a && a.prixDeBase() != null) {
            txtPrixPatient.setText(a.prixDeBase().toPlainString());
        } else {
            txtPrixPatient.setText("");
        }
    }

    // ----------------------------------------------- Note, clôture, annulation

    private void saveNote() {
        if (!isEnCours()) {
            return;
        }
        try {
            // lignes = null : seule la note est modifiée, les lignes restent intactes
            bind(consultationController.update(
                    new ConsultationUpdateRequest(current.idConsultation(), txtNote.getText().trim(), null)));
            refreshLists();
            setMessage("Note enregistrée", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
        }
    }

    private void terminer() {
        if (!isEnCours()) {
            return;
        }
        String message = "Clôturer la consultation #" + current.idConsultation() + " ?\n"
                + "Total : " + PanelSupport.formatMoney(computeTotal(current.lignes())) + "\n"
                + "Elle ne pourra plus être modifiée"
                + (current.idRdv() != null ? " et le RDV lié passera à TERMINE." : ".");
        if (!PanelSupport.confirm(this, message, "Confirmer la clôture")) {
            return;
        }
        try {
            // La note saisie est enregistrée avant la clôture, sinon elle serait perdue.
            consultationController.update(
                    new ConsultationUpdateRequest(current.idConsultation(), txtNote.getText().trim(), null));
            ConsultationDetailsDto done = consultationController.terminer(current.idConsultation());
            bind(done);
            refreshLists();
            setMessage("Consultation #" + done.idConsultation() + " clôturée", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
            reloadCurrentQuietly();
        }
    }

    private void annuler() {
        if (!isEnCours()) {
            return;
        }
        if (!PanelSupport.confirm(this,
                "Annuler la consultation #" + current.idConsultation() + " ?\n"
                        + "Elle passera en lecture seule.",
                "Confirmer l'annulation")) {
            return;
        }
        try {
            ConsultationDetailsDto done = consultationController.annuler(current.idConsultation());
            bind(done);
            refreshLists();
            setMessage("Consultation #" + done.idConsultation() + " annulée", true);
        } catch (RuntimeException ex) {
            showFailure(ex);
            reloadCurrentQuietly();
        }
    }

    /** Resynchronise l'affichage avec la base après une erreur (ex. statut modifié ailleurs). */
    private void reloadCurrentQuietly() {
        if (current == null) {
            return;
        }
        try {
            bind(consultationController.getById(current.idConsultation()));
        } catch (RuntimeException ignored) {
            // l'erreur initiale est déjà affichée
        }
    }

    // ------------------------------------------------------- Etat / binding

    private void bind(ConsultationDetailsDto details) {
        current = details;
        lblIdConsultation.setText(String.valueOf(details.idConsultation()));
        lblIdRdv.setText(details.idRdv() == null ? "—" : String.valueOf(details.idRdv()));
        txtIdPatient.setText(details.idPatient() == null ? "" : String.valueOf(details.idPatient()));
        txtIdMedecin.setText(details.idMedecin() == null ? "" : String.valueOf(details.idMedecin()));
        txtNote.setText(details.noteMedecin() == null ? "" : details.noteMedecin());
        ligneModel.setRows(details.lignes());
        lblTotal.setText(PanelSupport.formatMoney(computeTotal(details.lignes())));
        applyState();
    }

    /** Total affiché = somme des prixPatient × quantité de chaque ligne. */
    static BigDecimal computeTotal(List<LigneConsultationDto> lignes) {
        BigDecimal total = BigDecimal.ZERO;
        if (lignes != null) {
            for (LigneConsultationDto l : lignes) {
                if (l.prixPatient() == null || l.quantite() == null) {
                    continue;
                }
                total = total.add(l.prixPatient().multiply(BigDecimal.valueOf(l.quantite())));
            }
        }
        return total;
    }

    private boolean isEnCours() {
        return current != null && current.statut() == StatutConsultation.EN_COURS;
    }

    /** Active / désactive chaque contrôle selon l'état courant. */
    private void applyState() {
        boolean loaded = current != null;
        boolean enCours = isEnCours();

        // Identité : modifiable uniquement avant le démarrage
        txtIdPatient.setEditable(!loaded);
        txtIdMedecin.setEditable(!loaded && idMedecinConnecte == null);
        txtNote.setEditable(!loaded || enCours);

        btnStartLibre.setEnabled(!loaded);
        btnStartFromRdv.setEnabled(!loaded && tableRdv.getSelectedRow() >= 0);
        btnNouvelle.setEnabled(loaded);

        btnSaveNote.setEnabled(enCours);
        btnTerminer.setEnabled(enCours);
        btnAnnuler.setEnabled(enCours);

        cmbActes.setEnabled(enCours);
        txtNumDent.setEnabled(enCours);
        txtQuantite.setEnabled(enCours);
        txtPrixPatient.setEnabled(enCours);
        btnAddLigne.setEnabled(enCours);
        btnRemoveLigne.setEnabled(enCours && tableLignes.getSelectedRow() >= 0);

        if (!loaded) {
            lblStatut.setText("Aucune consultation");
            lblStatut.setForeground(null);
        } else {
            StatutConsultation s = current.statut();
            lblStatut.setText(s == null ? "—" : s.name()
                    + (enCours ? "" : " (lecture seule)"));
            lblStatut.setForeground(s == StatutConsultation.EN_COURS ? OK_COLOR
                    : s == StatutConsultation.ANNULEE ? KO_COLOR : WARN_COLOR);
        }
    }

    private String currentNoteOrNull() {
        String note = txtNote.getText().trim();
        return note.isEmpty() ? null : note;
    }

    private void showFailure(RuntimeException ex) {
        String message = PanelSupport.messageOf(ex);
        setMessage(message, false);
        PanelSupport.showError(this, message);
    }

    private void setMessage(String message, boolean success) {
        lblMessage.setForeground(success ? OK_COLOR : KO_COLOR);
        lblMessage.setText(message);
    }
}
