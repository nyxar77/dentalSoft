package ma.dentalSoft.service.security.api;

import ma.dentalSoft.dto.security.AuthRequest;
import ma.dentalSoft.dto.security.AuthResult;
import ma.dentalSoft.dto.security.UserPrincipal;

/**
 * Service d'authentification et de gestion de la session courante.
 */
public interface AuthService {

    AuthResult authenticate(AuthRequest request);

    void logout();

    UserPrincipal getCurrentPrincipal();
}
