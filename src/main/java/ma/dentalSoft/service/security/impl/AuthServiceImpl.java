package ma.dentalSoft.service.security.impl;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.security.AuthRequest;
import ma.dentalSoft.dto.security.AuthResult;
import ma.dentalSoft.dto.security.UserPrincipal;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.security.api.AuthService;
import ma.dentalSoft.service.security.api.LoginFormValidator;
import ma.dentalSoft.service.security.api.PasswordEncoder;
import ma.dentalSoft.shared.consoleLog.ConsoleLogger;

/**
 * Implémentation du service d'authentification adossée à {@link UserRepo}.
 */
public class AuthServiceImpl implements AuthService {

    private final UserRepo userRepo;
    private final LoginFormValidator validator;
    private final PasswordEncoder passwordEncoder;
    private volatile UserPrincipal currentPrincipal;

    public AuthServiceImpl(
            UserRepo userRepo,
            LoginFormValidator validator,
            PasswordEncoder passwordEncoder) {
        this.userRepo = Objects.requireNonNull(userRepo, "UserRepo est obligatoire");
        this.validator = Objects.requireNonNull(validator, "LoginFormValidator est obligatoire");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "PasswordEncoder est obligatoire");
    }

    @Override
    public AuthResult authenticate(AuthRequest request) {
        Map<String, String> fieldErrors = validator.validate(request);
        if (!fieldErrors.isEmpty()) {
            return AuthResult.failure("Veuillez corriger les champs en erreur.", fieldErrors);
        }

        String normalizedEmail = request.login().trim().toLowerCase(Locale.ROOT);
        try {
            var userOpt = userRepo.findByEmail(normalizedEmail);
            if (userOpt.isEmpty()) {
                return AuthResult.failure("Identifiants incorrects.");
            }

            User user = userOpt.get();
            if (!passwordEncoder.matches(request.password(), user.getMotDePasse())) {
                return AuthResult.failure("Identifiants incorrects.");
            }

            String specialite = (user instanceof Medecin medecin) ? medecin.getSpecialite() : null;
            UserPrincipal principal = new UserPrincipal(
                    user.getId(),
                    user.getNom(),
                    user.getEmail(),
                    user.getRole(),
                    specialite);
            this.currentPrincipal = principal;
            ConsoleLogger.info("Session ouverte pour " + principal.nom() + " (" + principal.role() + ")");
            return AuthResult.success(principal);
        } catch (RepositoryException e) {
            ConsoleLogger.error("Erreur lors de l'authentification", e);
            return AuthResult.failure("Erreur technique lors de l'accès à la base de données.");
        }
    }

    @Override
    public void logout() {
        if (currentPrincipal != null) {
            ConsoleLogger.info("Déconnexion de " + currentPrincipal.nom());
        }
        this.currentPrincipal = null;
    }

    @Override
    public UserPrincipal getCurrentPrincipal() {
        return currentPrincipal;
    }
}
