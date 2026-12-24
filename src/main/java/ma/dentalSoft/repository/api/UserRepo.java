package ma.dentalSoft.repository.api;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;

/**
 * Contrat d'accès aux données des utilisateurs.
 */
public interface UserRepo extends CrudRepo<User, Long> {

    Optional<User> findByEmail(String email);

    default boolean existsByEmailAndIdNot(String email, Long excludedId) {
        return findByEmail(email)
                .map(u -> excludedId == null || !excludedId.equals(u.getId()))
                .orElse(false);
    }

    default List<User> findByRole(Role role) {
        if (role == null) {
            return findAll();
        }
        return findAll().stream()
                .filter(u -> u.getRole() == role)
                .toList();
    }

    default List<User> search(String query, Role roleFilter) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return findAll().stream()
                .filter(u -> roleFilter == null || u.getRole() == roleFilter)
                .filter(u -> {
                    if (normalized.isEmpty()) {
                        return true;
                    }
                    String spec = (u instanceof Medecin m && m.getSpecialite() != null)
                            ? m.getSpecialite().toLowerCase(Locale.ROOT)
                            : "";
                    return (u.getNom() != null && u.getNom().toLowerCase(Locale.ROOT).contains(normalized))
                            || (u.getEmail() != null && u.getEmail().toLowerCase(Locale.ROOT).contains(normalized))
                            || spec.contains(normalized);
                })
                .toList();
    }

    default boolean updatePassword(Long userId, String encodedPassword) {
        User existing = findById(userId);
        if (existing == null || encodedPassword == null || encodedPassword.isBlank()) {
            return false;
        }
        existing.setMotDePasse(encodedPassword);
        return update(existing);
    }

    default boolean updateRole(Long userId, Role newRole, String specialite) {
        User existing = findById(userId);
        if (existing == null || newRole == null) {
            return false;
        }
        existing.setRole(newRole);
        if (existing instanceof Medecin medecin) {
            medecin.setSpecialite(newRole == Role.MEDECIN ? specialite : null);
        }
        return update(existing);
    }

    default long countByRole(Role role) {
        if (role == null) {
            return 0L;
        }
        return findAll().stream()
                .filter(u -> u.getRole() == role)
                .count();
    }
}
