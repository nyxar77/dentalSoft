package ma.dentalSoft.service.validation;

import java.util.regex.Pattern;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.dto.PasswordChangeDTO;
import ma.dentalSoft.dto.RoleChangeDTO;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.dto.UserUpdateDTO;

/**
 * Règles de validation métier pour les comptes utilisateurs (création, modification,
 * changement de rôle et changement de mot de passe).
 */
public final class UserValidator {

    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private UserValidator() {
    }

    public static void validateCreation(UserCreateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les informations de l'utilisateur sont obligatoires");
        }
        validateNom(dto.nom());
        validateEmail(dto.email());
        validateRawPassword(dto.motDePasse());
        validateRoleAndSpecialite(dto.role(), dto.specialite());
    }

    public static void validateUpdate(UserUpdateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les informations de modification sont obligatoires");
        }
        if (dto.id() == null || dto.id() <= 0) {
            throw new IllegalArgumentException("L'identifiant de l'utilisateur est invalide");
        }
        validateNom(dto.nom());
        validateEmail(dto.email());
        validateRoleAndSpecialite(dto.role(), dto.specialite());
    }

    public static void validateRoleChange(RoleChangeDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les informations de changement de rôle sont obligatoires");
        }
        if (dto.userId() == null || dto.userId() <= 0) {
            throw new IllegalArgumentException("L'identifiant de l'utilisateur est invalide");
        }
        validateRoleAndSpecialite(dto.nouveauRole(), dto.specialite());
    }

    public static void validatePasswordChange(PasswordChangeDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les informations de changement de mot de passe sont obligatoires");
        }
        if (dto.userId() == null || dto.userId() <= 0) {
            throw new IllegalArgumentException("L'identifiant de l'utilisateur est invalide");
        }
        validateRawPassword(dto.nouveauMotDePasse());
        if (dto.confirmationMotDePasse() == null
                || !dto.nouveauMotDePasse().equals(dto.confirmationMotDePasse())) {
            throw new IllegalArgumentException("La confirmation du mot de passe ne correspond pas");
        }
    }

    private static void validateNom(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de l'utilisateur est obligatoire");
        }
        if (nom.trim().length() > 100) {
            throw new IllegalArgumentException("Le nom ne doit pas dépasser 100 caractères");
        }
    }

    private static void validateEmail(String email) {
        if (email == null || email.isBlank() || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("L'adresse email est invalide");
        }
        if (email.trim().length() > 150) {
            throw new IllegalArgumentException("L'adresse email ne doit pas dépasser 150 caractères");
        }
    }

    private static void validateRawPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins " + MIN_PASSWORD_LENGTH + " caractères");
        }
    }

    private static void validateRoleAndSpecialite(Role role, String specialite) {
        if (role == null) {
            throw new IllegalArgumentException("Le rôle de l'utilisateur est obligatoire");
        }
        if (role == Role.MEDECIN && (specialite == null || specialite.isBlank())) {
            throw new IllegalArgumentException("La spécialité est obligatoire pour un médecin");
        }
        if (role != Role.MEDECIN && specialite != null && !specialite.isBlank()) {
            throw new IllegalArgumentException("Seul un médecin peut avoir une spécialité");
        }
        if (specialite != null && specialite.trim().length() > 100) {
            throw new IllegalArgumentException("La spécialité ne doit pas dépasser 100 caractères");
        }
    }
}
