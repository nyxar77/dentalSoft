package ma.dentalSoft.service.security.api;

/**
 * Contrat d'encodage et de vérification des mots de passe.
 */
public interface PasswordEncoder {

    String encode(CharSequence rawPassword);

    boolean matches(CharSequence rawPassword, String encodedPassword);
}
