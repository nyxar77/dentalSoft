package ma.dentalSoft.service.validation;

import ma.dentalSoft.domain.Role;
import ma.dentalSoft.dto.UserCreateDTO;

/**
 * Règles de validation métier de base pour les comptes utilisateurs.
 */
public final class UserValidator {

    private static final int MIN_PASSWORD_LENGTH = 6;

    private UserValidator() {
    }

    public static void validateCreation(UserCreateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les informations de l'utilisateur sont obligatoires");
        }
        if (dto.nom() == null || dto.nom().isBlank()) {
            throw new IllegalArgumentException("Le nom de l'utilisateur est obligatoire");
        }
        if (dto.email() == null || dto.email().isBlank() || !dto.email().contains("@")) {
            throw new IllegalArgumentException("L'adresse email est invalide");
        }
        if (dto.motDePasse() == null || dto.motDePasse().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins " + MIN_PASSWORD_LENGTH + " caractères");
        }
        if (dto.role() == null) {
            throw new IllegalArgumentException("Le rôle de l'utilisateur est obligatoire");
        }
        if (dto.role() == Role.MEDECIN && (dto.specialite() == null || dto.specialite().isBlank())) {
            throw new IllegalArgumentException("La spécialité est obligatoire pour un médecin");
        }
        if (dto.role() != Role.MEDECIN && dto.specialite() != null && !dto.specialite().isBlank()) {
            throw new IllegalArgumentException("Seul un médecin peut avoir une spécialité");
        }
    }
}
