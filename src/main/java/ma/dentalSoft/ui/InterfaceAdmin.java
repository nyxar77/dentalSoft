package ma.dentalSoft.ui;

import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.ui.views.DentalSoftWorkspaceFrame;

/**
 * Fenêtre dédiée à l'espace Administrateur (Tableau de bord Utilisateurs & UserManagementPanel).
 */
public class InterfaceAdmin extends DentalSoftWorkspaceFrame {

    public InterfaceAdmin(UserPrincipal principal, Runnable onLogout) {
        super(principal, onLogout);
    }
}
