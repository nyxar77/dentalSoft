package ma.dentalSoft.ui.models;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalSoft.dto.RdvDisponibleDto;

public class RdvDisponibleTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Date", "Heure", "Patient", "Motif", "Statut"
    };

    private final List<RdvDisponibleDto> rows = new ArrayList<>();

    public void setRows(List<RdvDisponibleDto> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public RdvDisponibleDto getAt(int rowIndex) {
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
            case 0, 3 -> Long.class;
            case 1 -> LocalDate.class;
            case 2 -> LocalTime.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        RdvDisponibleDto r = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> r.idRdv();
            case 1 -> r.date();
            case 2 -> r.heure();
            case 3 -> r.idPatient();
            case 4 -> r.motif();
            case 5 -> r.statut() == null ? null : r.statut().name();
            default -> null;
        };
    }
}
