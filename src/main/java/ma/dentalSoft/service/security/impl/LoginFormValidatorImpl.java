package ma.dentalSoft.service.security.impl;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import ma.dentalSoft.dto.security.AuthRequest;
import ma.dentalSoft.service.security.api.LoginFormValidator;

/**
 * Contrôle la présence, la taille et le format des identifiants saisis au login.
 */
public class LoginFormValidatorImpl implements LoginFormValidator {

    private static final int LOGIN_MIN = 3;
    private static final int LOGIN_MAX = 150;
    private static final int PASSWORD_MIN = 4;
    private static final int PASSWORD_MAX = 128;

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern USERNAME =
            Pattern.compile("^[A-Za-z0-9._-]+$");

    @Override
    public Map<String, String> validate(AuthRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (request == null) {
            errors.put("_global", "Formulaire invalide (requête null).");
            return errors;
        }

        String login = request.login() == null ? null : request.login().trim();
        String password = request.password();

        if (login == null || login.isEmpty()) {
            errors.put("login", "L'identifiant (email) est obligatoire.");
        } else if (login.length() < LOGIN_MIN) {
            errors.put("login", "L'identifiant doit contenir au moins " + LOGIN_MIN + " caractères.");
        } else if (login.length() > LOGIN_MAX) {
            errors.put("login", "L'identifiant ne doit pas dépasser " + LOGIN_MAX + " caractères.");
        } else if (containsControlChars(login)) {
            errors.put("login", "L'identifiant contient des caractères invalides.");
        } else if (login.contains(" ")) {
            errors.put("login", "L'identifiant ne doit pas contenir d'espaces.");
        } else if (!EMAIL.matcher(login).matches() && !USERNAME.matcher(login).matches()) {
            errors.put("login", "Identifiant invalide : utilisez un email valide.");
        }

        if (password == null || password.isBlank()) {
            errors.put("password", "Le mot de passe est obligatoire.");
        } else if (password.length() < PASSWORD_MIN) {
            errors.put("password", "Le mot de passe doit contenir au moins " + PASSWORD_MIN + " caractères.");
        } else if (password.length() > PASSWORD_MAX) {
            errors.put("password", "Le mot de passe est trop long (max " + PASSWORD_MAX + ").");
        } else if (containsControlChars(password)) {
            errors.put("password", "Le mot de passe contient des caractères invalides.");
        }

        if (login != null && password != null && !login.isEmpty() && !password.isBlank() && login.equals(password)) {
            errors.put("_global", "L'identifiant et le mot de passe ne doivent pas être identiques.");
        }

        return errors;
    }

    private static boolean containsControlChars(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }
}
