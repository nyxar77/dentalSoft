package ma.dentalSoft.dto;

/**
 * Statistiques agrégées des comptes utilisateurs du cabinet.
 */
public record UserStatsDTO(
        long total,
        long admins,
        long medecins,
        long secretaires
) {
}
