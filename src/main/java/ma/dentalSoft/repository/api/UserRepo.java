package ma.dentalSoft.repository.api;

import java.util.Optional;
import ma.dentalSoft.domain.User;

/**
 * Contrat d'accès aux données des utilisateurs.
 */
public interface UserRepo extends CrudRepo<User, Long> {

    Optional<User> findByEmail(String email);
}
