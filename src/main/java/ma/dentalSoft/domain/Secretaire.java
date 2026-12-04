package ma.dentalSoft.domain;

/**
 * Compte secrétaire du cabinet dentaire.
 */
public final class Secretaire extends User {

    public Secretaire() {
        super(Role.SECRETAIRE);
    }

    public Secretaire(Long id, String nom, String email, String motDePasse) {
        super(id, nom, email, motDePasse, Role.SECRETAIRE);
    }
}
