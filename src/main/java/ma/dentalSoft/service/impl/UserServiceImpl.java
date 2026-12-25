package ma.dentalSoft.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import ma.dentalSoft.domain.Admin;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.Secretaire;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.PasswordChangeDTO;
import ma.dentalSoft.dto.RoleChangeDTO;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.dto.UserStatsDTO;
import ma.dentalSoft.dto.UserUpdateDTO;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.api.UserService;
import ma.dentalSoft.service.security.api.PasswordEncoder;
import ma.dentalSoft.service.security.impl.BCryptPasswordEncoder;
import ma.dentalSoft.service.validation.UserValidator;

/**
 * Implémentation complète du service de gestion des utilisateurs :
 * CRUD polymorphique, unicité d'email, hachage BCrypt, recherche/filtrage,
 * promotion/rétrogradation de rôle, changement de mot de passe et garde-fous admin.
 */
public final class UserServiceImpl implements UserService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepo userRepo) {
        this(userRepo, new BCryptPasswordEncoder());
    }

    public UserServiceImpl(UserRepo userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = Objects.requireNonNull(userRepo, "Le repository des utilisateurs ne peut pas être null");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "Le PasswordEncoder ne peut pas être null");
    }

    @Override
    public List<User> findAll() {
        return userRepo.findAll();
    }

    @Override
    public List<User> findByRole(Role role) {
        return userRepo.findByRole(role);
    }

    @Override
    public List<User> search(String query, Role roleFilter) {
        return userRepo.search(query, roleFilter);
    }

    @Override
    public User findById(Long idUser) {
        return userRepo.findById(idUser);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userRepo.findByEmail(email);
    }

    @Override
    public User creerUtilisateur(UserCreateDTO request) {
        UserValidator.validateCreation(request);

        String normalizedEmail = normalizeEmail(request.email());
        if (userRepo.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalStateException("Cette adresse email est déjà utilisée : " + normalizedEmail);
        }

        String encodedPassword = passwordEncoder.encode(request.motDePasse());
        User newUser = buildPolymorphicUser(
                null,
                request.nom().trim(),
                normalizedEmail,
                encodedPassword,
                request.role(),
                request.specialite()
        );

        return userRepo.save(newUser);
    }

    @Override
    public User modifierUtilisateur(UserUpdateDTO request) {
        UserValidator.validateUpdate(request);

        User existing = requireExistingUser(request.id());
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepo.existsByEmailAndIdNot(normalizedEmail, existing.getId())) {
            throw new IllegalStateException("Cette adresse email est déjà utilisée : " + normalizedEmail);
        }

        if (existing.getRole() == Role.ADMIN && request.role() != Role.ADMIN) {
            ensureNotLastAdmin(existing.getId());
        }

        User updated = buildPolymorphicUser(
                existing.getId(),
                request.nom().trim(),
                normalizedEmail,
                existing.getMotDePasse(),
                request.role(),
                request.specialite()
        );

        boolean ok = userRepo.update(updated);
        if (!ok) {
            throw new ServiceException("Impossible de mettre à jour l'utilisateur #" + request.id());
        }
        return userRepo.findById(existing.getId());
    }

    @Override
    public User changerRole(RoleChangeDTO request, Long currentAdminId) {
        UserValidator.validateRoleChange(request);

        User existing = requireExistingUser(request.userId());
        if (existing.getRole() == Role.ADMIN && request.nouveauRole() != Role.ADMIN) {
            if (currentAdminId != null && currentAdminId.equals(existing.getId())) {
                throw new IllegalStateException(
                        "Vous ne pouvez pas rétrograder votre propre compte administrateur.");
            }
            ensureNotLastAdmin(existing.getId());
        }

        String normalizedSpecialite = request.nouveauRole() == Role.MEDECIN
                ? request.specialite().trim()
                : null;

        boolean ok = userRepo.updateRole(existing.getId(), request.nouveauRole(), normalizedSpecialite);
        if (!ok) {
            throw new ServiceException("Impossible de changer le rôle de l'utilisateur #" + request.userId());
        }
        return userRepo.findById(existing.getId());
    }

    @Override
    public void changerMotDePasse(PasswordChangeDTO request) {
        UserValidator.validatePasswordChange(request);
        requireExistingUser(request.userId());

        String encodedPassword = passwordEncoder.encode(request.nouveauMotDePasse());
        boolean ok = userRepo.updatePassword(request.userId(), encodedPassword);
        if (!ok) {
            throw new ServiceException("Impossible de modifier le mot de passe de l'utilisateur #" + request.userId());
        }
    }

    @Override
    public boolean supprimerUtilisateur(Long idUser, Long currentAdminId) {
        if (idUser == null || idUser <= 0) {
            throw new IllegalArgumentException("L'identifiant de l'utilisateur est invalide");
        }

        User existing = requireExistingUser(idUser);
        if (currentAdminId != null && currentAdminId.equals(existing.getId())) {
            throw new IllegalStateException("Vous ne pouvez pas supprimer votre propre compte administrateur.");
        }
        if (existing.getRole() == Role.ADMIN) {
            ensureNotLastAdmin(existing.getId());
        }

        try {
            return userRepo.deleteById(idUser);
        } catch (RepositoryException e) {
            throw new ServiceException(
                    "Impossible de supprimer cet utilisateur car il est lié à des données existantes "
                            + "(rendez-vous, consultations, dossiers médicaux ou mouvements de stock).",
                    e);
        }
    }

    @Override
    public UserStatsDTO getStatistiques() {
        long admins = userRepo.countByRole(Role.ADMIN);
        long medecins = userRepo.countByRole(Role.MEDECIN);
        long secretaires = userRepo.countByRole(Role.SECRETAIRE);
        return new UserStatsDTO(admins + medecins + secretaires, admins, medecins, secretaires);
    }

    private User requireExistingUser(Long idUser) {
        User existing = userRepo.findById(idUser);
        if (existing == null) {
            throw new IllegalArgumentException("Utilisateur introuvable (ID=" + idUser + ")");
        }
        return existing;
    }

    private void ensureNotLastAdmin(Long adminId) {
        long adminCount = userRepo.countByRole(Role.ADMIN);
        if (adminCount <= 1) {
            throw new IllegalStateException(
                    "Impossible de retirer les droits du dernier administrateur du cabinet (ID=" + adminId + ").");
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static User buildPolymorphicUser(
            Long id,
            String nom,
            String email,
            String encodedPassword,
            Role role,
            String specialite) {
        return switch (role) {
            case ADMIN -> new Admin(id, nom, email, encodedPassword);
            case MEDECIN -> new Medecin(id, nom, email, encodedPassword, specialite.trim());
            case SECRETAIRE -> new Secretaire(id, nom, email, encodedPassword);
        };
    }
}
