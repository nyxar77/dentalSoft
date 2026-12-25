package ma.dentalSoft.dto;

/**
 * DTO de réinitialisation ou modification du mot de passe d'un utilisateur.
 */
public record PasswordChangeDTO(
        Long userId,
        String nouveauMotDePasse,
        String confirmationMotDePasse
) {
}
