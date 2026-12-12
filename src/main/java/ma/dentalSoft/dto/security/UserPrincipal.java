package ma.dentalSoft.dto.security;

import ma.dentalSoft.domain.Role;

/**
 * Identité de l'utilisateur authentifié conservée en session.
 */
public record UserPrincipal(
        Long id,
        String nom,
        String email,
        Role role,
        String specialite
) { }
