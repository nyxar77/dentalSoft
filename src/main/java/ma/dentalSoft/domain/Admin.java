package ma.dentalSoft.domain;

/**
 * Compte administrateur du cabinet dentaire.
 */
public final class Admin extends User {

    public Admin() {
        super(Role.ADMIN);
    }

    public Admin(Long id, String nom, String email, String motDePasse) {
        super(id, nom, email, motDePasse, Role.ADMIN);
    }
}
