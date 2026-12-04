package ma.dentalSoft.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import ma.dentalSoft.domain.Admin;
import ma.dentalSoft.domain.Medecin;
import ma.dentalSoft.domain.Secretaire;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.repository.api.UserRepo;
import ma.dentalSoft.service.api.UserService;
import ma.dentalSoft.service.validation.UserValidator;

/**
 * Première implémentation du service utilisateurs (Semaine 1 : validation, unicité email et création).
 */
public final class UserServiceImpl implements UserService {

    private final UserRepo userRepo;

    public UserServiceImpl(UserRepo userRepo) {
        this.userRepo = Objects.requireNonNull(userRepo, "Le repository des utilisateurs ne peut pas être null");
    }

    @Override
    public List<User> findAll() {
        return userRepo.findAll();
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

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepo.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalStateException("Cette adresse email est déjà utilisée : " + normalizedEmail);
        }

        String trimmedNom = request.nom().trim();
        User newUser = switch (request.role()) {
            case ADMIN -> new Admin(null, trimmedNom, normalizedEmail, request.motDePasse());
            case MEDECIN -> new Medecin(
                    null,
                    trimmedNom,
                    normalizedEmail,
                    request.motDePasse(),
                    request.specialite().trim()
            );
            case SECRETAIRE -> new Secretaire(null, trimmedNom, normalizedEmail, request.motDePasse());
        };

        return userRepo.save(newUser);
    }
}
