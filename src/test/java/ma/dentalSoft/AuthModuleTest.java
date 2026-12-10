package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import ma.dentalSoft.domain.Admin;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.security.AuthRequest;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.security.impl.AuthServiceImpl;
import ma.dentalSoft.service.security.impl.BCryptPasswordEncoder;
import ma.dentalSoft.service.security.impl.LoginFormValidatorImpl;
import ma.dentalSoft.service.shared.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.Test;

class AuthModuleTest {

    @Test
    void bcryptEncoderHashesAndVerifiesAndSupportsLegacyDemoPasswords() {
        var encoder = new BCryptPasswordEncoder(4);
        String hashed = encoder.encode("Secret123!");

        assertTrue(hashed.startsWith("$2a$"));
        assertTrue(encoder.matches("Secret123!", hashed));
        assertFalse(encoder.matches("WrongPass!", hashed));

        // Legacy plaintext seed compatibility
        assertTrue(encoder.matches("admin123", "admin123"));
        assertFalse(encoder.matches("wrong", "admin123"));
    }

    @Test
    void loginValidatorRejectsMissingOrInvalidFields() {
        var validator = new LoginFormValidatorImpl();

        var emptyErrors = validator.validate(new AuthRequest("", ""));
        assertTrue(emptyErrors.containsKey("login"));
        assertTrue(emptyErrors.containsKey("password"));

        var sameErrors = validator.validate(new AuthRequest("admin123", "admin123"));
        assertTrue(sameErrors.containsKey("_global"));

        var validErrors = validator.validate(new AuthRequest("admin@dentalsoft.ma", "admin123"));
        assertTrue(validErrors.isEmpty());
    }

    @Test
    void authServiceAuthenticatesBcryptAndPlaintextUsersAndTracksSession() {
        var encoder = new BCryptPasswordEncoder(4);
        List<User> users = List.of(
                new Admin(1L, "Admin Principal", "admin@dentalsoft.ma", "admin123"),
                new Medecin(2L, "Dr. Salma", "salma@dentalsoft.ma", encoder.encode("medPass99"), "Orthodontie"));

        UserRepo stubRepo = new InMemoryUserRepo(users);
        var authService = new AuthServiceImpl(stubRepo, new LoginFormValidatorImpl(), encoder);

        // Plaintext demo account
        var adminResult = authService.authenticate(new AuthRequest("admin@dentalsoft.ma", "admin123"));
        assertTrue(adminResult.isSuccess());
        assertNotNull(adminResult.getPrincipal());
        assertEquals(Role.ADMIN, adminResult.getPrincipal().role());
        assertEquals(adminResult.getPrincipal(), authService.getCurrentPrincipal());

        // Logout clears session
        authService.logout();
        assertNull(authService.getCurrentPrincipal());

        // BCrypt account + specialite preserved
        var medResult = authService.authenticate(new AuthRequest("salma@dentalsoft.ma", "medPass99"));
        assertTrue(medResult.isSuccess());
        assertEquals("Orthodontie", medResult.getPrincipal().specialite());

        // Wrong password fails
        var badResult = authService.authenticate(new AuthRequest("salma@dentalsoft.ma", "wrongPass"));
        assertFalse(badResult.isSuccess());
        assertNull(badResult.getPrincipal());
    }

    @Test
    void jdbcTransactionManagerCommitsAndRollsBackCleanly() {
        AtomicBoolean autoCommit = new AtomicBoolean(true);
        AtomicBoolean committed = new AtomicBoolean(false);
        AtomicBoolean rolledBack = new AtomicBoolean(false);

        Connection proxyConn = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> autoCommit.get();
                    case "setAutoCommit" -> {
                        autoCommit.set((Boolean) args[0]);
                        yield null;
                    }
                    case "commit" -> {
                        committed.set(true);
                        yield null;
                    }
                    case "rollback" -> {
                        rolledBack.set(true);
                        yield null;
                    }
                    default -> null;
                });

        var txManager = new JdbcTransactionManager(proxyConn);
        String result = txManager.execute(() -> "ok");
        assertEquals("ok", result);
        assertTrue(committed.get());
        assertFalse(rolledBack.get());
        assertTrue(autoCommit.get());

        committed.set(false);
        assertThrows(ServiceException.class, () -> txManager.execute(() -> {
            throw new IllegalStateException("boom");
        }));
        assertFalse(committed.get());
        assertTrue(rolledBack.get());
        assertTrue(autoCommit.get());
    }

    private static final class InMemoryUserRepo implements UserRepo {
        private final List<User> data;

        private InMemoryUserRepo(List<User> data) {
            this.data = new ArrayList<>(data);
        }

        @Override
        public List<User> findAll() {
            return List.copyOf(data);
        }

        @Override
        public User findById(Long id) {
            return data.stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
        }

        @Override
        public User save(User entity) {
            data.add(entity);
            return entity;
        }

        @Override
        public boolean update(User entity) {
            return true;
        }

        @Override
        public boolean delete(User entity) {
            return data.remove(entity);
        }

        @Override
        public boolean deleteById(Long id) {
            return data.removeIf(u -> u.getId().equals(id));
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return data.stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        }
    }
}
