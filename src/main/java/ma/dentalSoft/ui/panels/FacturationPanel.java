package ma.dentalSoft.ui.panels;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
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
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.CaisseSummaryDTO;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.dto.FactureDetailsDTO;
import ma.dentalSoft.dto.PaiementDTO;
import ma.dentalSoft.service.export.FacturePdfExporter;
import ma.dentalSoft.ui.controllers.FactureController;
import ma.dentalSoft.ui.models.FactureTableModel;
import ma.dentalSoft.ui.palette.Theme;
import ma.dentalSoft.ui.palette.alert.Alert;
import ma.dentalSoft.ui.palette.components.RoundedPanel;
import ma.dentalSoft.ui.palette.fields.CustomTextField;

/**
 * Panneau Swing complet du module Facturation, Paiements &amp; Caisse (Personne 2 — Sprint 2).
 * Intègre :
 * <ul>
 *   <li>Indicateurs temps réel de caisse (total facturé, encaissé, impayés, taux d'encaissement)</li>
 *   <li>Création de facture automatique depuis une consultation ou saisie manuelle</li>
 *   <li>Enregistrement transactionnel des paiements complets ou partiels</li>
 *   <li>Export PDF conforme aux règles métier avec logo cabinet et détail des actes</li>
 * </ul>
 */
public final class FacturationPanel extends JPanel {

    private static final String FILTER_ALL = "Tous les statuts";

    private final transient FactureController controller;
    private final boolean canManageBilling;

    private final FactureTableModel tableModel = new FactureTableModel();
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<FactureTableModel> sorter = new TableRowSorter<>(tableModel);

    private final JLabel lblSubtitle = new JLabel();
    private final JLabel lblTotalFacture = new JLabel("0.00 MAD");
    private final JLabel lblTotalFactureCap = new JLabel("0 facture");
    private final JLabel lblTotalEncaisse = new JLabel("0.00 MAD");
    private final JLabel lblTotalEncaisseCap = new JLabel("0 payée");
    private final JLabel lblResteAPayer = new JLabel("0.00 MAD");
    private final JLabel lblResteAPayerCap = new JLabel("0 impayée");
    private final JLabel lblTauxEncaissement = new JLabel("0.0 %");
    private final JLabel lblTauxCap = new JLabel("Répartition caisse");

    private final CustomTextField searchField = new CustomTextField("Rechercher (réf., consultation, date)...");
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
            FILTER_ALL,
            StatutFacture.NON_PAYEE.name(),
            StatutFacture.PARTIELLE.name(),
            StatutFacture.PAYEE.name()
    });

    private JButton btnPayer;
    private JButton btnExportPdf;
    private JButton btnDetails;

    public FacturationPanel(FactureController controller, Role role) {
        this.controller = Objects.requireNonNull(controller, "FactureController ne peut pas être null");
        this.canManageBilling = role == Role.SECRETAIRE || role == Role.ADMIN;

        setLayout(new BorderLayout(0, Theme.SPACE_MD));
        setOpaque(false);

        add(buildKpiRow(), BorderLayout.NORTH);
        add(buildMainCard(), BorderLayout.CENTER);

        refreshData();
    }

    public FactureTableModel getTableModel() {
        return tableModel;
    }

    public JTable getTable() {
        return table;
    }

    public void refreshData() {
        List<Facture> factures;
        CaisseSummaryDTO summary;
        try {
            factures = controller.listerFactures();
            summary = controller.calculerResumeCaisse();
        } catch (Exception e) {
            factures = List.of();
            summary = new CaisseSummaryDTO(0, 0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        tableModel.setRows(factures);
        lblSubtitle.setText(factures.isEmpty()
                ? "Aucune facture enregistrée pour le moment"
                : factures.size() + " facture(s) · Suivi financier & encaissements");

        lblTotalFacture.setText(formatMoney(summary.totalFacture()));
        lblTotalFactureCap.setText(summary.nombreFactures() + " facture(s) émise(s)");

        lblTotalEncaisse.setText(formatMoney(summary.totalEncaisse()));
        lblTotalEncaisseCap.setText(summary.nombrePayees() + " facture(s) soldée(s)");

        int impayeesCount = summary.nombreNonPayees() + summary.nombrePartielles();
        lblResteAPayer.setText(formatMoney(summary.totalResteAPayer()));
        lblResteAPayerCap.setText(impayeesCount + " dossier(s) en attente");

        lblTauxEncaissement.setText(summary.getTauxEncaissement().toPlainString() + " %");
        lblTauxCap.setText(summary.nombrePartielles() + " partielle(s) · " + summary.nombreNonPayees() + " non payée(s)");

        updateSelectionButtons();
    }

    private JPanel buildKpiRow() {
        var row = new JPanel(new GridLayout(1, 4, Theme.SPACE_SM, Theme.SPACE_SM));
        row.setOpaque(false);
        row.add(kpiCard("Total facturé", lblTotalFacture, lblTotalFactureCap, Theme.Symbol.FINANCE, Theme.primary()));
        row.add(kpiCard("Caisse encaissée", lblTotalEncaisse, lblTotalEncaisseCap, Theme.Symbol.SAVE, Theme.SUCCESS));
        row.add(kpiCard("Reste à payer", lblResteAPayer, lblResteAPayerCap, Theme.Symbol.EMERGENCY, Theme.ERROR));
        row.add(kpiCard("Taux d'encaissement", lblTauxEncaissement, lblTauxCap, Theme.Symbol.DETAILS, Theme.accent()));
        return row;
    }

    private JPanel buildMainCard() {
        var card = new RoundedPanel(new BorderLayout(0, Theme.SPACE_MD), 16, Theme.surface(), Theme.border());
        card.setBorder(new EmptyBorder(18, 22, 18, 22));

        // En-tête + filtres + actions
        var header = new JPanel(new BorderLayout(12, Theme.SPACE_SM));
        header.setOpaque(false);

        var titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        var heading = new JLabel("Facturation, Paiements & Caisse");
        heading.setFont(Theme.font(Font.BOLD, 20));
        heading.setForeground(Theme.text());
        lblSubtitle.setFont(Theme.font(Font.PLAIN, 13));
        lblSubtitle.setForeground(Theme.textMuted());
        titles.add(heading);
        titles.add(lblSubtitle);

        var filtersBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filtersBar.setOpaque(false);

        Theme.style(searchField);
        searchField.setPreferredSize(new Dimension(240, 38));
        filtersBar.add(searchField);

        statusFilter.setFont(Theme.font(Font.PLAIN, 13));
        statusFilter.setPreferredSize(new Dimension(150, 38));
        statusFilter.addActionListener(e -> applyFilters());
        filtersBar.add(statusFilter);

        var refreshBtn = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        refreshBtn.addActionListener(e -> refreshData());
        filtersBar.add(refreshBtn);

        var topLine = new JPanel(new BorderLayout(12, 0));
        topLine.setOpaque(false);
        topLine.add(titles, BorderLayout.WEST);
        topLine.add(filtersBar, BorderLayout.EAST);

        // Barre d'actions métier
        var actionsBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionsBar.setOpaque(false);

        if (canManageBilling) {
            var btnNew = Theme.actionButton("Nouvelle facture", Theme.Symbol.ADD, true);
            btnNew.addActionListener(e -> openCreateFactureDialog());
            actionsBar.add(btnNew);

            btnPayer = Theme.actionButton("Enregistrer un paiement", Theme.Symbol.FINANCE, false);
            btnPayer.addActionListener(e -> openPaiementDialog());
            actionsBar.add(btnPayer);
        }

        btnDetails = Theme.actionButton("Détails", Theme.Symbol.DETAILS, false);
        btnDetails.addActionListener(e -> openDetailsDialog());
        actionsBar.add(btnDetails);

        btnExportPdf = Theme.actionButton("Exporter PDF", Theme.Symbol.CERTIFICATE, false);
        btnExportPdf.addActionListener(e -> handleExportPdf());
        actionsBar.add(btnExportPdf);

        header.add(topLine, BorderLayout.NORTH);
        header.add(actionsBar, BorderLayout.SOUTH);

        configureTable();

        var scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.border()));
        scroll.getViewport().setBackground(Theme.surface());

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void configureTable() {
        table.setRowHeight(38);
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
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12));
        table.getTableHeader().setBackground(Theme.surfaceAlt());
        table.getTableHeader().setForeground(Theme.textMuted());
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.setFillsViewportHeight(true);

        var renderer = new FactureCellRenderer();
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        table.setRowSorter(sorter);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectionButtons();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && getSelectedFacture() != null) {
                    openDetailsDialog();
                }
            }
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { applyFilters(); }

            @Override
            public void removeUpdate(DocumentEvent e) { applyFilters(); }

            @Override
            public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
    }

    private void applyFilters() {
        String query = searchField.getText().trim();
        Object selectedStatus = statusFilter.getSelectedItem();
        String statusStr = selectedStatus == null ? FILTER_ALL : selectedStatus.toString();

        List<RowFilter<FactureTableModel, Object>> filters = new ArrayList<>();
        if (!query.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(query)));
        }
        if (!FILTER_ALL.equals(statusStr)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(statusStr) + "$", 6));
        }

        if (filters.isEmpty()) {
            sorter.setRowFilter(null);
        } else if (filters.size() == 1) {
            sorter.setRowFilter(filters.get(0));
        } else {
            sorter.setRowFilter(RowFilter.andFilter(filters));
        }
    }

    private Facture getSelectedFacture() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return tableModel.getAt(modelRow);
    }

    private void updateSelectionButtons() {
        Facture selected = getSelectedFacture();
        boolean hasSelection = selected != null;
        if (btnDetails != null) {
            btnDetails.setEnabled(hasSelection);
        }
        if (btnExportPdf != null) {
            btnExportPdf.setEnabled(hasSelection);
        }
        if (btnPayer != null) {
            btnPayer.setEnabled(hasSelection && selected.getStatut() != StatutFacture.PAYEE);
        }
    }

    // ==================== DIALOGUE CRÉATION FACTURE ====================

    private void openCreateFactureDialog() {
        List<Consultation> facturables;
        try {
            facturables = controller.listerConsultationsFacturables();
        } catch (Exception e) {
            facturables = List.of();
        }

        Window owner = SwingUtilities.getWindowAncestor(this);
        var dialog = new JDialog(owner, "Générer une nouvelle facture", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);

        var root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.surface());
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        var title = new JLabel("Création d'une facture");
        title.setFont(Theme.font(Font.BOLD, 17));
        title.setForeground(Theme.text());
        root.add(title, BorderLayout.NORTH);

        var form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        var rbAuto = new JRadioButton("Calcul automatique depuis une consultation");
        var rbManual = new JRadioButton("Saisie manuelle (consultation + montant)");
        rbAuto.setOpaque(false);
        rbManual.setOpaque(false);
        rbAuto.setForeground(Theme.text());
        rbManual.setForeground(Theme.text());
        var modeGroup = new ButtonGroup();
        modeGroup.add(rbAuto);
        modeGroup.add(rbManual);

        boolean hasFacturables = !facturables.isEmpty();
        rbAuto.setSelected(hasFacturables);
        rbAuto.setEnabled(hasFacturables);
        rbManual.setSelected(!hasFacturables);

        var comboModel = new DefaultComboBoxModel<ConsultationOption>();
        for (Consultation c : facturables) {
            BigDecimal montant = BigDecimal.ZERO;
            try {
                montant = controller.calculerMontantConsultation(c.getIdConsultation());
            } catch (Exception ignored) {
                // Fallback 0.00
            }
            comboModel.addElement(new ConsultationOption(c, montant));
        }
        var consultCombo = new JComboBox<>(comboModel);
        consultCombo.setFont(Theme.font(Font.PLAIN, 13));
        var lblAutoTotal = new JLabel("Montant calculé : 0.00 MAD");
        lblAutoTotal.setFont(Theme.font(Font.BOLD, 13));
        lblAutoTotal.setForeground(Theme.accent());

        Runnable syncAutoLabel = () -> {
            ConsultationOption opt = (ConsultationOption) consultCombo.getSelectedItem();
            if (opt != null) {
                lblAutoTotal.setText("Montant auto (somme actes) : " + formatMoney(opt.montantCalcule()));
            } else {
                lblAutoTotal.setText("Aucune consultation non facturée disponible");
            }
        };
        consultCombo.addActionListener(e -> syncAutoLabel.run());
        syncAutoLabel.run();

        var txtConsultId = new JTextField(12);
        var txtMontant = new JTextField(12);
        var txtDate = new JTextField(LocalDate.now().toString(), 12);

        Runnable toggleMode = () -> {
            boolean auto = rbAuto.isSelected();
            consultCombo.setEnabled(auto);
            txtConsultId.setEnabled(!auto);
            txtMontant.setEnabled(!auto);
            txtDate.setEnabled(!auto);
        };
        rbAuto.addActionListener(e -> toggleMode.run());
        rbManual.addActionListener(e -> toggleMode.run());
        toggleMode.run();

        int rowIdx = 0;
        gbc.gridx = 0; gbc.gridy = rowIdx++; gbc.gridwidth = 2;
        form.add(rbAuto, gbc);

        gbc.gridy = rowIdx++;
        form.add(consultCombo, gbc);

        gbc.gridy = rowIdx++;
        form.add(lblAutoTotal, gbc);

        gbc.gridy = rowIdx++;
        form.add(rbManual, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = rowIdx; gbc.gridx = 0; gbc.weightx = 0.35;
        form.add(styledLabel("ID Consultation :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        form.add(txtConsultId, gbc);
        rowIdx++;

        gbc.gridy = rowIdx; gbc.gridx = 0; gbc.weightx = 0.35;
        form.add(styledLabel("Montant total (MAD) :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        form.add(txtMontant, gbc);
        rowIdx++;

        gbc.gridy = rowIdx; gbc.gridx = 0; gbc.weightx = 0.35;
        form.add(styledLabel("Date (AAAA-MM-JJ) :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        form.add(txtDate, gbc);

        root.add(form, BorderLayout.CENTER);

        var footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        var btnCancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        btnCancel.addActionListener(e -> dialog.dispose());
        var btnSave = Theme.actionButton("Générer", Theme.Symbol.SAVE, true);
        btnSave.addActionListener(e -> {
            try {
                Facture created;
                if (rbAuto.isSelected()) {
                    ConsultationOption opt = (ConsultationOption) consultCombo.getSelectedItem();
                    if (opt == null) {
                        Alert.warning(dialog, "Veuillez sélectionner une consultation à facturer.");
                        return;
                    }
                    created = controller.genererFactureDepuisConsultation(opt.consultation().getIdConsultation());
                } else {
                    Long idConsult = Long.parseLong(txtConsultId.getText().trim());
                    BigDecimal montant = parseMoney(txtMontant.getText());
                    LocalDate date = txtDate.getText().trim().isEmpty()
                            ? LocalDate.now()
                            : LocalDate.parse(txtDate.getText().trim());
                    created = controller.creerFacture(new FactureCreateDTO(idConsult, montant, date));
                }
                dialog.dispose();
                refreshData();
                Alert.success(this, "Facture " + FacturePdfExporter.formatInvoiceNumber(created)
                        + " créée avec succès (" + formatMoney(created.getMontantTotal()) + ").");
            } catch (NumberFormatException | DateTimeParseException ex) {
                Alert.error(dialog, "Format de saisie invalide : vérifiez l'identifiant, le montant et la date (AAAA-MM-JJ).");
            } catch (Exception ex) {
                Alert.error(dialog, ex.getMessage());
            }
        });
        footer.add(btnCancel);
        footer.add(btnSave);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(470, dialog.getPreferredSize().height));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ==================== DIALOGUE ENCAISSEMENT PAIEMENT ====================

    private void openPaiementDialog() {
        Facture selected = getSelectedFacture();
        if (selected == null) {
            Alert.warning(this, "Veuillez sélectionner une facture dans le tableau.");
            return;
        }
        if (selected.getStatut() == StatutFacture.PAYEE) {
            Alert.info(this, "Cette facture est déjà entièrement réglée.");
            return;
        }

        Window owner = SwingUtilities.getWindowAncestor(this);
        var dialog = new JDialog(owner, "Enregistrer un paiement", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);

        var root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.surface());
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        var heading = new JLabel("Paiement — " + FacturePdfExporter.formatInvoiceNumber(selected));
        heading.setFont(Theme.font(Font.BOLD, 17));
        heading.setForeground(Theme.text());
        root.add(heading, BorderLayout.NORTH);

        var form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        BigDecimal reste = selected.getResteAPayer().setScale(2, RoundingMode.HALF_UP);
        var txtMontant = new JTextField(reste.toPlainString(), 14);
        txtMontant.setFont(Theme.font(Font.BOLD, 14));

        var btnFull = Theme.actionButton("Solder le reste", Theme.Symbol.FINANCE, false);
        btnFull.addActionListener(e -> txtMontant.setText(reste.toPlainString()));

        int r = 0;
        gbc.gridx = 0; gbc.gridy = r; gbc.weightx = 0.45;
        form.add(styledLabel("Montant total :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.55;
        form.add(boldValueLabel(formatMoney(selected.getMontantTotal()), Theme.text()), gbc);
        r++;

        gbc.gridx = 0; gbc.gridy = r;
        form.add(styledLabel("Déjà encaissé :"), gbc);
        gbc.gridx = 1;
        form.add(boldValueLabel(formatMoney(selected.getMontantPaye()), Theme.SUCCESS), gbc);
        r++;

        gbc.gridx = 0; gbc.gridy = r;
        form.add(styledLabel("Reste à payer :"), gbc);
        gbc.gridx = 1;
        form.add(boldValueLabel(formatMoney(reste), Theme.ERROR), gbc);
        r++;

        gbc.gridx = 0; gbc.gridy = r;
        form.add(styledLabel("Montant du versement (MAD) :"), gbc);
        gbc.gridx = 1;
        form.add(txtMontant, gbc);
        r++;

        gbc.gridx = 1; gbc.gridy = r;
        form.add(btnFull, gbc);

        root.add(form, BorderLayout.CENTER);

        var footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        var btnCancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        btnCancel.addActionListener(e -> dialog.dispose());
        var btnConfirm = Theme.actionButton("Valider le paiement", Theme.Symbol.SAVE, true);
        btnConfirm.addActionListener(e -> {
            try {
                BigDecimal versement = parseMoney(txtMontant.getText());
                Facture updated = controller.enregistrerPaiement(new PaiementDTO(selected.getId(), versement));
                dialog.dispose();
                refreshData();
                Alert.success(this, "Paiement enregistré (" + formatMoney(versement) + ").\n"
                        + "Nouveau statut : " + updated.getStatut()
                        + " · Reste à payer : " + formatMoney(updated.getResteAPayer()));
            } catch (NumberFormatException ex) {
                Alert.error(dialog, "Veuillez saisir un montant numérique valide (ex. 250.00).");
            } catch (Exception ex) {
                Alert.error(dialog, ex.getMessage());
            }
        });
        footer.add(btnCancel);
        footer.add(btnConfirm);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(440, dialog.getPreferredSize().height));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ==================== DIALOGUE DÉTAILS & EXPORT PDF ====================

    private void openDetailsDialog() {
        Facture selected = getSelectedFacture();
        if (selected == null) {
            return;
        }
        try {
            FactureDetailsDTO details = controller.consulterDetailsFacture(selected.getId());
            var sb = new StringBuilder();
            sb.append("Référence : ").append(FacturePdfExporter.formatInvoiceNumber(details.facture())).append('\n');
            sb.append("Date : ").append(Theme.formatDate(details.facture().getDate())).append('\n');
            sb.append("Consultation : #").append(details.facture().getIdConsultation()).append('\n');
            if (details.patient() != null) {
                sb.append("Patient : ")
                        .append(details.patient().getPrenom()).append(' ')
                        .append(details.patient().getNom()).append('\n');
            }
            sb.append("Statut : ").append(details.facture().getStatut()).append('\n');
            sb.append("Total : ").append(formatMoney(details.facture().getMontantTotal()))
                    .append("  |  Payé : ").append(formatMoney(details.facture().getMontantPaye()))
                    .append("  |  Reste : ").append(formatMoney(details.facture().getResteAPayer()))
                    .append("\n\n");
            sb.append("Actes facturés :\n");
            if (details.lignes().isEmpty()) {
                sb.append("  • Forfait soins dentaires (aucune ligne d'acte détaillée)\n");
            } else {
                for (LigneConsultation l : details.lignes()) {
                    String label = l.getActe() != null ? l.getActe().getLibelle() : "Acte #" + l.getIdActe();
                    String dent = l.getNumDent() != null ? " [Dent " + l.getNumDent() + "]" : "";
                    sb.append("  • ").append(label).append(dent)
                            .append(" × ").append(l.getQuantite() == null ? 1 : l.getQuantite())
                            .append(" — ").append(formatMoney(l.getMontantLigne())).append('\n');
                }
            }

            Window owner = SwingUtilities.getWindowAncestor(this);
            var dialog = new JDialog(owner, "Détails de la facture", Dialog.ModalityType.APPLICATION_MODAL);
            var area = new JTextArea(sb.toString());
            area.setEditable(false);
            area.setFont(Theme.font(Font.PLAIN, 13));
            area.setBackground(Theme.surface());
            area.setForeground(Theme.text());
            area.setBorder(new EmptyBorder(12, 14, 12, 14));

            var root = new JPanel(new BorderLayout(0, 10));
            root.setBackground(Theme.surface());
            root.setBorder(new EmptyBorder(14, 16, 14, 16));
            root.add(new JScrollPane(area), BorderLayout.CENTER);

            var footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            footer.setOpaque(false);
            var btnPdf = Theme.actionButton("Exporter PDF", Theme.Symbol.CERTIFICATE, false);
            btnPdf.addActionListener(e -> {
                dialog.dispose();
                handleExportPdf();
            });
            var btnClose = Theme.actionButton("Fermer", Theme.Symbol.CANCEL_ACTION, true);
            btnClose.addActionListener(e -> dialog.dispose());
            footer.add(btnPdf);
            footer.add(btnClose);
            root.add(footer, BorderLayout.SOUTH);

            dialog.setContentPane(root);
            dialog.setSize(480, 360);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        } catch (Exception ex) {
            Alert.error(this, ex.getMessage());
        }
    }

    private void handleExportPdf() {
        Facture selected = getSelectedFacture();
        if (selected == null) {
            Alert.warning(this, "Veuillez sélectionner une facture à exporter.");
            return;
        }

        var chooser = new JFileChooser();
        chooser.setDialogTitle("Enregistrer la facture au format PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("Document PDF (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File(FacturePdfExporter.formatInvoiceNumber(selected) + ".pdf"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        Path target = file.getName().toLowerCase().endsWith(".pdf")
                ? file.toPath()
                : Path.of(file.getAbsolutePath() + ".pdf");

        try {
            Path generated = controller.exporterFacturePdf(selected.getId(), target);
            Alert.success(this, "Facture PDF générée avec succès :\n" + generated);
        } catch (Exception ex) {
            Alert.error(this, "Échec de l'export PDF : " + ex.getMessage());
        }
    }

    // ==================== HELPERS VISUELS ====================

    private static JPanel kpiCard(
            String title, JLabel valueLabel, JLabel captionLabel, Theme.Symbol symbol, Color accentColor) {
        var card = new RoundedPanel(new BorderLayout(12, 0), 16, Theme.surface(), Theme.border());
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        var iconPill = new RoundedPanel(new BorderLayout(), 12, Theme.surfaceAlt(), Theme.border());
        iconPill.setPreferredSize(new Dimension(44, 44));
        iconPill.add(new JLabel(Theme.symbol(symbol, 22, accentColor), SwingConstants.CENTER), BorderLayout.CENTER);

        var iconWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        iconWrap.setOpaque(false);
        iconWrap.add(iconPill);

        var textBox = new JPanel(new GridLayout(3, 1, 0, 2));
        textBox.setOpaque(false);

        var titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.font(Font.BOLD, 12));
        titleLbl.setForeground(Theme.textMuted());

        valueLabel.setFont(Theme.font(Font.BOLD, 21));
        valueLabel.setForeground(Theme.text());

        captionLabel.setFont(Theme.font(Font.PLAIN, 11));
        captionLabel.setForeground(accentColor);

        textBox.add(titleLbl);
        textBox.add(valueLabel);
        textBox.add(captionLabel);

        card.add(iconWrap, BorderLayout.WEST);
        card.add(textBox, BorderLayout.CENTER);
        return card;
    }

    private static JLabel styledLabel(String text) {
        var lbl = new JLabel(text);
        lbl.setFont(Theme.font(Font.PLAIN, 13));
        lbl.setForeground(Theme.textMuted());
        return lbl;
    }

    private static JLabel boldValueLabel(String text, Color color) {
        var lbl = new JLabel(text);
        lbl.setFont(Theme.font(Font.BOLD, 13));
        lbl.setForeground(color);
        return lbl;
    }

    private static BigDecimal parseMoney(String raw) {
        String cleaned = raw == null ? "" : raw.trim().replace(',', '.');
        return new BigDecimal(cleaned);
    }

    private static String formatMoney(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount;
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString() + " MAD";
    }

    private record ConsultationOption(Consultation consultation, BigDecimal montantCalcule) {
        @Override
        public String toString() {
            return "Consultation #" + consultation.getIdConsultation()
                    + " (Patient #" + consultation.getIdPatient()
                    + ", " + consultation.getStatut()
                    + ") — " + formatMoney(montantCalcule);
        }
    }

    private static final class FactureCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            var comp = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            comp.setBorder(new EmptyBorder(0, 12, 0, 12));

            if (!isSelected) {
                comp.setBackground(row % 2 == 0 ? Theme.surface() : Theme.surfaceAlt());
                comp.setForeground(Theme.text());
            }

            if (column == 6 && value != null) {
                String statut = value.toString();
                comp.setFont(Theme.font(Font.BOLD, 12));
                if (StatutFacture.PAYEE.name().equals(statut)) {
                    comp.setForeground(Theme.SUCCESS);
                } else if (StatutFacture.PARTIELLE.name().equals(statut)) {
                    comp.setForeground(Theme.WARNING);
                } else if (StatutFacture.NON_PAYEE.name().equals(statut)) {
                    comp.setForeground(Theme.ERROR);
                }
            } else if (column == 0) {
                comp.setFont(Theme.font(Font.BOLD, 13));
            } else {
                comp.setFont(Theme.font(Font.PLAIN, 13));
            }
            return comp;
        }
    }
}
