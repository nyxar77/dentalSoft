package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.impl.UserServiceImpl;
import ma.dentalSoft.ui.controllers.UserController;
import org.junit.jupiter.api.Test;

class UserModuleTest {

    @Test
    void createsPolymorphicUsersByRole() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo()));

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
    }

    @Test
    void enforcesSpecialiteRuleAndEmailUniqueness() {
        var controller = new UserController(new UserServiceImpl(new InMemoryUserRepo()));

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
        public boolean delete(User element) {
            return element != null && deleteById(element.getId());
        }

        @Override
        public boolean deleteById(Long identity) {
            return store.remove(identity) != null;
        }
    }
}
