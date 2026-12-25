package ma.dentalSoft.ui;

import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.ui.views.DentalSoftWorkspaceFrame;

/**
 * Fenêtre dédiée à l'espace Médecin.
 */
public class InterfaceMedecin extends DentalSoftWorkspaceFrame {

    public InterfaceMedecin(UserPrincipal principal, Runnable onLogout) {
        super(principal, onLogout);
    }
}
