package ma.dentalSoft.dto;

import ma.dentalSoft.domain.Role;

/**
 * DTO de mise à jour des informations d'un utilisateur existant.
 */
public record UserUpdateDTO(
        Long id,
        String nom,
        String email,
        Role role,
        String specialite
) {
}
