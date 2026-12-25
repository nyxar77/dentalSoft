package ma.dentalSoft.ui.controllers;

import java.util.Objects;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.dto.security.AuthRequest;
import ma.dentalSoft.dto.security.AuthResult;
import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.service.security.api.AuthService;
import ma.dentalSoft.shared.consoleLog.ConsoleLogger;
import ma.dentalSoft.ui.InterfaceAdmin;
import ma.dentalSoft.ui.InterfaceMedecin;
import ma.dentalSoft.ui.palette.alert.Alert;
import ma.dentalSoft.ui.views.DentalSoftWorkspaceFrame;
import ma.dentalSoft.ui.views.LoginUI;

/**
 * Contrôleur orchestrant la fenêtre de connexion et l'ouverture de l'espace de travail DentalSoft.
 */
public class LoginControllerImpl implements LoginController {

    private final AuthService authService;
    private LoginUI view;

    public LoginControllerImpl(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "AuthService est obligatoire");
    }

    @Override
    public void showLoginView() {
        ConsoleLogger.info("Ouverture de l'écran de connexion DentalSoft...");
        if (view == null || !view.isDisplayable()) {
            view = new LoginUI(this);
        }
        view.clearErrors();
        view.setVisible(true);
    }

    @Override
    public void onLoginRequested(String login, String password) {
        String normalizedLogin = (login == null) ? "" : login.trim();
        String rawPassword = (password == null) ? "" : password;

        AuthResult result = authService.authenticate(new AuthRequest(normalizedLogin, rawPassword));

        if (!result.getFieldErrors().isEmpty()) {
            view.showFieldErrors(result.getFieldErrors());
            return;
        }

        if (!result.isSuccess() || result.getPrincipal() == null) {
            view.showGlobalError(result.getMessage());
            return;
        }

        UserPrincipal principal = result.getPrincipal();
        view.rememberSuccessfulLogin(principal.email());
        Alert.success(view, "Bienvenue " + principal.nom());
        view.dispose();
        onLoginSuccess(principal);
    }

    @Override
    public void onCancelRequested() {
        if (Alert.confirm(view, "Voulez-vous quitter DentalSoft ?")) {
            view.dispose();
        }
    }

    @Override
    public void onLoginSuccess(UserPrincipal principal) {
        ConsoleLogger.log("CONNEXION RÉUSSIE : " + principal.nom() + " [" + principal.role() + "]");
        Runnable onLogout = () -> {
            authService.logout();
            showLoginView();
        };
        DentalSoftWorkspaceFrame workspace = switch (principal.role()) {
            case ADMIN -> new InterfaceAdmin(principal, onLogout);
            case MEDECIN -> new InterfaceMedecin(principal, onLogout);
            case SECRETAIRE -> new DentalSoftWorkspaceFrame(principal, onLogout);
        };
        workspace.setVisible(true);
    }
}
