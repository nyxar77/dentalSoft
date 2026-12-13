package ma.dentalSoft.dto.security;

/**
 * Requête d'authentification (email/identifiant et mot de passe).
 */
public record AuthRequest(String login, String password) { }
