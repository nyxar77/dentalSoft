package ma.dentalSoft.dto;

import ma.dentalSoft.domain.Role;

/**
 * DTO de création d'un utilisateur (Admin, Medecin ou Secretaire).
 */
public record UserCreateDTO(
        String nom,
        String email,
        String motDePasse,
        Role role,
        String specialite
) {
}
