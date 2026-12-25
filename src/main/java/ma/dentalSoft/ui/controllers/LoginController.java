package ma.dentalSoft.ui.controllers;

import ma.dentalSoft.dto.security.UserPrincipal;

/** Contrôleur de la fenêtre d'authentification DentalSoft. */
public interface LoginController {

    void showLoginView();

    void onLoginRequested(String login, String password);

    void onCancelRequested();

    void onLoginSuccess(UserPrincipal principal);
}
