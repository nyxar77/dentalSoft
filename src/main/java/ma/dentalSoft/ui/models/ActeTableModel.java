package ma.dentalSoft.ui.models;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalSoft.dto.ActeSummaryDto;

/** TableModel du catalogue des actes (Admin). */
public class ActeTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Code", "Libellé", "Prix de base", "Actif"
    };

    private final List<ActeSummaryDto> rows = new ArrayList<>();

    public void setRows(List<ActeSummaryDto> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public ActeSummaryDto getAt(int rowIndex) {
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
            case 0 -> Long.class;
            case 3 -> BigDecimal.class;
            case 4 -> Boolean.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ActeSummaryDto a = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> a.idActe();
            case 1 -> a.code();
            case 2 -> a.libelle();
            case 3 -> a.prixDeBase();
            case 4 -> Boolean.TRUE.equals(a.actif());
            default -> null;
        };
    }
}
