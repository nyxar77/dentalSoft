package ma.dentalSoft.service.security.api;

import java.util.Map;
import ma.dentalSoft.dto.security.AuthRequest;

/**
 * Valide les champs saisis dans le formulaire de connexion.
 */
public interface LoginFormValidator {

    /**
     * Retourne les erreurs associées aux clés {@code login}, {@code password} ou {@code _global}.
     */
    Map<String, String> validate(AuthRequest request);
}
