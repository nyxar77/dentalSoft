package ma.dentalSoft.ui.models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalSoft.dto.ConsultationSummaryDto;

/** TableModel de l'historique des consultations (ouverture d'une consultation existante). */
public class ConsultationSummaryTableModel extends AbstractTableModel {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String[] COLUMNS = {"ID", "Date", "Patient", "Médecin", "Statut", "Actes"};

    private final List<ConsultationSummaryDto> rows = new ArrayList<>();

    public void setRows(List<ConsultationSummaryDto> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public ConsultationSummaryDto getAt(int rowIndex) {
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
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 0, 2, 3 -> Long.class;
            case 5 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ConsultationSummaryDto c = rows.get(rowIndex);
        LocalDateTime date = c.dateConsultation();
        return switch (columnIndex) {
            case 0 -> c.idConsultation();
            case 1 -> date == null ? "" : date.format(FMT);
            case 2 -> c.idPatient();
            case 3 -> c.idMedecin();
            case 4 -> c.statut() == null ? "" : c.statut().name();
            case 5 -> c.nombreLignes();
            default -> null;
        };
    }
}
