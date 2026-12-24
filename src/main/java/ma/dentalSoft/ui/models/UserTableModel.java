package ma.dentalSoft.ui.models;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;

/**
 * Modèle de table Swing pour la liste des utilisateurs (Admin, Médecin, Secrétaire).
 */
public final class UserTableModel extends AbstractTableModel {

    public static final int COL_ID = 0;
    public static final int COL_NOM = 1;
    public static final int COL_EMAIL = 2;
    public static final int COL_ROLE = 3;
    public static final int COL_SPECIALITE = 4;

    private static final String[] COLUMNS = {
            "ID",
            "Nom complet",
            "Adresse email",
            "Rôle",
            "Spécialité"
    };

    private List<User> rows = new ArrayList<>();

    public void setUsers(List<User> users) {
        this.rows = users == null ? new ArrayList<>() : new ArrayList<>(users);
        fireTableDataChanged();
    }

    public User getUserAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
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
            case COL_ID -> Long.class;
            default -> String.class;
        };
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        User u = rows.get(rowIndex);
        return switch (columnIndex) {
            case COL_ID -> u.getId();
            case COL_NOM -> u.getNom();
            case COL_EMAIL -> u.getEmail();
            case COL_ROLE -> u.getRole() == null ? "-" : u.getRole().name();
            case COL_SPECIALITE -> {
                if (u instanceof Medecin medecin && medecin.getSpecialite() != null && !medecin.getSpecialite().isBlank()) {
                    yield medecin.getSpecialite();
                }
                yield u.getRole() == Role.MEDECIN ? "Non renseignée" : "—";
            }
            default -> "";
        };
    }
}
