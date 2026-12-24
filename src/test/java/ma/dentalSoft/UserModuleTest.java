package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import ma.dentalSoft.domain.Admin;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.Secretaire;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.PasswordChangeDTO;
import ma.dentalSoft.dto.RoleChangeDTO;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.dto.UserUpdateDTO;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.impl.UserServiceImpl;
import ma.dentalSoft.service.security.api.PasswordEncoder;
import ma.dentalSoft.service.security.impl.BCryptPasswordEncoder;
import ma.dentalSoft.ui.controllers.UserController;
import org.junit.jupiter.api.Test;

class UserModuleTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Test
    void createsPolymorphicUsersByRoleWithBcryptHashing() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo(), passwordEncoder));

        var admin = controller.creerUtilisateur(
                new UserCreateDTO("Karim", "karim@dentalsoft.ma", "secret123", Role.ADMIN, null)
        );
        var medecin = controller.creerUtilisateur(
                new UserCreateDTO("Dr. Salma", "salma@dentalsoft.ma", "secret123", Role.MEDECIN, "Orthodontie")
        );
        var secretaire = controller.creerUtilisateur(
                new UserCreateDTO("Nadia", "nadia@dentalsoft.ma", "secret123", Role.SECRETAIRE, null)
        );

        assertInstanceOf(Admin.class, admin);
        var createdMedecin = assertInstanceOf(Medecin.class, medecin);
        assertEquals("Orthodontie", createdMedecin.getSpecialite());
        assertInstanceOf(Secretaire.class, secretaire);
        assertEquals(3, controller.listerUtilisateurs().size());

        // Password must be BCrypt-hashed and verifiable
        assertNotEquals("secret123", admin.getMotDePasse());
        assertTrue(admin.getMotDePasse().startsWith("$2a$"));
        assertTrue(passwordEncoder.matches("secret123", admin.getMotDePasse()));
    }

    @Test
    void enforcesSpecialiteRuleAndEmailUniqueness() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo(), passwordEncoder));

        assertThrows(
                IllegalArgumentException.class,
                () -> controller.creerUtilisateur(
                        new UserCreateDTO("Dr. SansSpec", "doc@dentalsoft.ma", "secret123", Role.MEDECIN, " ")
                )
        );

        controller.creerUtilisateur(
                new UserCreateDTO("Nadia", "Nadia@DentalSoft.ma", "secret123", Role.SECRETAIRE, null)
        );

        assertThrows(
                IllegalStateException.class,
                () -> controller.creerUtilisateur(
                        new UserCreateDTO("Autre", "nadia@dentalsoft.ma", "secret123", Role.ADMIN, null)
                )
        );
    }

    @Test
    void searchesAndFiltersUsersByQueryAndRole() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo(), passwordEncoder));
        controller.creerUtilisateur(new UserCreateDTO("Admin Un", "admin@dentalsoft.ma", "secret123", Role.ADMIN, null));
        controller.creerUtilisateur(new UserCreateDTO("Dr. Salma", "salma@dentalsoft.ma", "secret123", Role.MEDECIN, "Orthodontie"));
        controller.creerUtilisateur(new UserCreateDTO("Dr. Youssef", "youssef@dentalsoft.ma", "secret123", Role.MEDECIN, "Implantologie"));
        controller.creerUtilisateur(new UserCreateDTO("Nadia Tazi", "nadia@dentalsoft.ma", "secret123", Role.SECRETAIRE, null));

        assertEquals(2, controller.listerParRole(Role.MEDECIN).size());
        assertEquals(1, controller.rechercherUtilisateurs("implant", Role.MEDECIN).size());
        assertEquals(1, controller.rechercherUtilisateurs("nadia", null).size());
        assertEquals(0, controller.rechercherUtilisateurs("nadia", Role.ADMIN).size());

        var stats = controller.getStatistiques();
        assertEquals(4, stats.total());
        assertEquals(1, stats.admins());
        assertEquals(2, stats.medecins());
        assertEquals(1, stats.secretaires());
    }

    @Test
    void updatesUserAndChecksEmailConflicts() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo(), passwordEncoder));
        var admin = controller.creerUtilisateur(new UserCreateDTO("Admin", "admin@dentalsoft.ma", "secret123", Role.ADMIN, null));
        var sec = controller.creerUtilisateur(new UserCreateDTO("Nadia", "nadia@dentalsoft.ma", "secret123", Role.SECRETAIRE, null));

        var updated = controller.modifierUtilisateur(
                new UserUpdateDTO(sec.getId(), "Dr. Nadia", "nadia.doc@dentalsoft.ma", Role.MEDECIN, "Endodontie")
        );
        var medecin = assertInstanceOf(Medecin.class, updated);
        assertEquals("Dr. Nadia", medecin.getNom());
        assertEquals("Endodontie", medecin.getSpecialite());

        // Email conflict with existing admin must fail
        assertThrows(
                IllegalStateException.class,
                () -> controller.modifierUtilisateur(
                        new UserUpdateDTO(sec.getId(), "Dr. Nadia", admin.getEmail(), Role.MEDECIN, "Endodontie")
                )
        );
    }

    @Test
    void promotesDemotesAndProtectsLastAdminAndSelf() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo(), passwordEncoder));
        var admin = controller.creerUtilisateur(new UserCreateDTO("Admin Principal", "admin@dentalsoft.ma", "secret123", Role.ADMIN, null));
        var sec = controller.creerUtilisateur(new UserCreateDTO("Nadia", "nadia@dentalsoft.ma", "secret123", Role.SECRETAIRE, null));

        // Cannot demote the only admin
        assertThrows(
                IllegalStateException.class,
                () -> controller.changerRole(new RoleChangeDTO(admin.getId(), Role.SECRETAIRE, null), 999L)
        );

        // Promote secretaire to admin
        var promoted = controller.changerRole(new RoleChangeDTO(sec.getId(), Role.ADMIN, null), admin.getId());
        assertInstanceOf(Admin.class, promoted);
        assertEquals(2, controller.getStatistiques().admins());

        // Cannot demote yourself even when another admin exists
        assertThrows(
                IllegalStateException.class,
                () -> controller.changerRole(new RoleChangeDTO(admin.getId(), Role.SECRETAIRE, null), admin.getId())
        );

        // Demote promoted user to Medecin with specialite
        var demoted = controller.changerRole(
                new RoleChangeDTO(sec.getId(), Role.MEDECIN, "Parodontologie"),
                admin.getId()
        );
        var asMedecin = assertInstanceOf(Medecin.class, demoted);
        assertEquals("Parodontologie", asMedecin.getSpecialite());
    }

    @Test
    void changesPasswordWithValidationAndBcrypt() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo(), passwordEncoder));
        var user = controller.creerUtilisateur(new UserCreateDTO("Nadia", "nadia@dentalsoft.ma", "oldpass123", Role.SECRETAIRE, null));

        // Mismatch rejected
        assertThrows(
                IllegalArgumentException.class,
                () -> controller.changerMotDePasse(new PasswordChangeDTO(user.getId(), "newpass123", "different123"))
        );

        // Too short rejected
        assertThrows(
                IllegalArgumentException.class,
                () -> controller.changerMotDePasse(new PasswordChangeDTO(user.getId(), "123", "123"))
        );

        controller.changerMotDePasse(new PasswordChangeDTO(user.getId(), "newSecret99", "newSecret99"));
        var reloaded = controller.consulterUtilisateur(user.getId());
        assertTrue(passwordEncoder.matches("newSecret99", reloaded.getMotDePasse()));
        assertFalse(passwordEncoder.matches("oldpass123", reloaded.getMotDePasse()));
    }

    @Test
    void deletesUserWithSelfAndLastAdminGuards() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo(), passwordEncoder));
        var admin = controller.creerUtilisateur(new UserCreateDTO("Admin", "admin@dentalsoft.ma", "secret123", Role.ADMIN, null));
        var sec = controller.creerUtilisateur(new UserCreateDTO("Nadia", "nadia@dentalsoft.ma", "secret123", Role.SECRETAIRE, null));

        // Cannot delete self
        assertThrows(
                IllegalStateException.class,
                () -> controller.supprimerUtilisateur(admin.getId(), admin.getId())
        );

        // Cannot delete last admin
        assertThrows(
                IllegalStateException.class,
                () -> controller.supprimerUtilisateur(admin.getId(), 999L)
        );

        assertTrue(controller.supprimerUtilisateur(sec.getId(), admin.getId()));
        assertNull(controller.consulterUtilisateur(sec.getId()));
        assertEquals(1, controller.listerUtilisateurs().size());
    }

    private static final class InMemoryUserRepo implements UserRepo {
        private final Map<Long, User> store = new LinkedHashMap<>();
        private long sequence = 1L;

        @Override
        public List<User> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public User findById(Long identity) {
            return store.get(identity);
        }

        @Override
        public Optional<User> findByEmail(String email) {
            if (email == null) {
                return Optional.empty();
            }
            String target = email.trim().toLowerCase(Locale.ROOT);
            return store.values().stream()
                    .filter(u -> u.getEmail().toLowerCase(Locale.ROOT).equals(target))
                    .findFirst();
        }

        @Override
        public boolean existsByEmailAndIdNot(String email, Long excludedId) {
            if (email == null) {
                return false;
            }
            String target = email.trim().toLowerCase(Locale.ROOT);
            return store.values().stream()
                    .anyMatch(u -> u.getEmail().toLowerCase(Locale.ROOT).equals(target)
                            && (excludedId == null || !excludedId.equals(u.getId())));
        }

        @Override
        public List<User> findByRole(Role role) {
            if (role == null) {
                return findAll();
            }
            return store.values().stream()
                    .filter(u -> u.getRole() == role)
                    .toList();
        }

        @Override
        public List<User> search(String query, Role roleFilter) {
            String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            return store.values().stream()
                    .filter(u -> roleFilter == null || u.getRole() == roleFilter)
                    .filter(u -> {
                        if (normalized.isEmpty()) {
                            return true;
                        }
                        String spec = (u instanceof Medecin m && m.getSpecialite() != null)
                                ? m.getSpecialite().toLowerCase(Locale.ROOT)
                                : "";
                        return u.getNom().toLowerCase(Locale.ROOT).contains(normalized)
                                || u.getEmail().toLowerCase(Locale.ROOT).contains(normalized)
                                || spec.contains(normalized);
                    })
                    .toList();
        }

        @Override
        public User save(User newElement) {
            newElement.setId(sequence++);
            store.put(newElement.getId(), newElement);
            return newElement;
        }

        @Override
        public boolean update(User newValuesElement) {
            if (newValuesElement == null || !store.containsKey(newValuesElement.getId())) {
                return false;
            }
            store.put(newValuesElement.getId(), newValuesElement);
            return true;
        }

        @Override
        public boolean updatePassword(Long userId, String encodedPassword) {
            User existing = store.get(userId);
            if (existing == null) {
                return false;
            }
            existing.setMotDePasse(encodedPassword);
            return true;
        }

        @Override
        public boolean updateRole(Long userId, Role newRole, String specialite) {
            User existing = store.get(userId);
            if (existing == null || newRole == null) {
                return false;
            }
            User replacement = switch (newRole) {
                case ADMIN -> new Admin(existing.getId(), existing.getNom(), existing.getEmail(), existing.getMotDePasse());
                case MEDECIN -> new Medecin(existing.getId(), existing.getNom(), existing.getEmail(), existing.getMotDePasse(), specialite);
                case SECRETAIRE -> new Secretaire(existing.getId(), existing.getNom(), existing.getEmail(), existing.getMotDePasse());
            };
            store.put(userId, replacement);
            return true;
        }

        @Override
        public long countByRole(Role role) {
            return store.values().stream().filter(u -> u.getRole() == role).count();
        }

        @Override
        public boolean delete(User element) {
            return element != null && deleteById(element.getId());
        }

        @Override
        public boolean deleteById(Long identity) {
            return store.remove(identity) != null;
        }
    }
}
