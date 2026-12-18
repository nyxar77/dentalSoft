package ma.dentalSoft.ui.models;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalSoft.dto.LigneConsultationDto;

/** TableModel des lignes d'actes d'une consultation. */
public class LigneConsultationTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Code", "Libellé", "Dent", "Prix", "Qté", "Montant"
    };

    private final List<LigneConsultationDto> rows = new ArrayList<>();

    public void setRows(List<LigneConsultationDto> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public LigneConsultationDto getAt(int rowIndex) {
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
            case 3, 5 -> Integer.class;
            case 4, 6 -> BigDecimal.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        LigneConsultationDto l = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> l.idLigne();
            case 1 -> l.codeActe();
            case 2 -> l.libelleActe();
            case 3 -> l.numDent();
            case 4 -> l.prixPatient();
            case 5 -> l.quantite();
            case 6 -> l.montantLigne();
            default -> null;
        };
    }
}
