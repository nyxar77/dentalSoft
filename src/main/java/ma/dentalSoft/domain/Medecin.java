package ma.dentalSoft.domain;

import lombok.Getter;
import lombok.Setter;

/**
 * Compte médecin dentiste avec sa spécialité.
 */
@Getter
@Setter
public final class Medecin extends User {

    private String specialite;

    public Medecin() {
        super(Role.MEDECIN);
    }

    public Medecin(Long id, String nom, String email, String motDePasse, String specialite) {
        super(id, nom, email, motDePasse, Role.MEDECIN);
        this.specialite = specialite;
    }
}
