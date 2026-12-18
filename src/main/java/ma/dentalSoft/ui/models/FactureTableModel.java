package ma.dentalSoft.ui.models;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.service.export.FacturePdfExporter;
import ma.dentalSoft.ui.palette.Theme;

/**
 * Modèle de table Swing pour l'affichage et la sélection des factures.
 */
public final class FactureTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Référence", "Consultation", "Date", "Montant total", "Montant payé", "Reste à payer", "Statut"
    };

    private final transient List<Facture> rows = new ArrayList<>();

    public void setRows(List<Facture> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public Facture getAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= rows.size()) {
            return null;
        }
        return rows.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Facture f = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> FacturePdfExporter.formatInvoiceNumber(f);
            case 1 -> f.getIdConsultation() == null ? "—" : "#" + f.getIdConsultation();
            case 2 -> Theme.formatDate(f.getDate());
            case 3 -> formatMoney(f.getMontantTotal());
            case 4 -> formatMoney(f.getMontantPaye());
            case 5 -> formatMoney(f.getResteAPayer());
            case 6 -> f.getStatut() == null ? "-" : f.getStatut().name();
            default -> "";
        };
    }

    private static String formatMoney(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount;
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString() + " MAD";
    }
}
