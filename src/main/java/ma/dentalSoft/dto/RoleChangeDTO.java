package ma.dentalSoft.dto;

import ma.dentalSoft.domain.Role;

/**
 * DTO de promotion ou rétrogradation (changement de rôle) d'un utilisateur.
 */
public record RoleChangeDTO(
        Long userId,
        Role nouveauRole,
        String specialite
) {
}
