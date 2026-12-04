package ma.dentalSoft.domain;

import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * Classe abstraite commune aux comptes utilisateurs (Admin, Medecin, Secretaire).
 */
@Getter
@Setter
public abstract class User {

    private Long id;
    private String nom;
    private String email;
    private String motDePasse;
    private Role role;

    protected User(Role role) {
        this.role = role;
    }

    protected User(Long id, String nom, String email, String motDePasse, Role role) {
        this.id = id;
        this.nom = nom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.role = role;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        User user = (User) o;
        return Objects.equals(id, user.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName()
                + "{id=" + id
                + ", nom='" + nom + '\''
                + ", email='" + email + '\''
                + ", role=" + role
                + '}';
    }
}
