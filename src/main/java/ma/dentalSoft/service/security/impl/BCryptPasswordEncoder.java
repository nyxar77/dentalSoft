package ma.dentalSoft.service.security.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.service.security.api.PasswordEncoder;
import ma.dentalSoft.shared.consoleLog.ConsoleLogger;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Encodeur BCrypt avec rétrocompatibilité pour les mots de passe de démonstration non hachés.
 */
public class BCryptPasswordEncoder implements PasswordEncoder {

    private final int strength;

    public BCryptPasswordEncoder() {
        this(10);
    }

    public BCryptPasswordEncoder(int strength) {
        if (strength < 4 || strength > 31) {
            throw new ServiceException("La force BCrypt doit être comprise entre 4 et 31");
        }
        this.strength = strength;
    }

    @Override
    public String encode(CharSequence rawPassword) {
        if (rawPassword == null) {
            throw new ServiceException("Le mot de passe à encoder ne doit pas être null");
        }
        String salt = BCrypt.gensalt(strength);
        return BCrypt.hashpw(rawPassword.toString(), salt);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null || encodedPassword.isBlank()) {
            return false;
        }
        if (isBcryptHash(encodedPassword)) {
            try {
                return BCrypt.checkpw(rawPassword.toString(), encodedPassword);
            } catch (IllegalArgumentException e) {
                ConsoleLogger.error("Hash BCrypt invalide", e);
                return false;
            }
        }
        return MessageDigest.isEqual(
                rawPassword.toString().getBytes(StandardCharsets.UTF_8),
                encodedPassword.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isBcryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }
}
