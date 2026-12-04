package ma.dentalSoft.ui.controllers;

import java.util.List;
import java.util.Objects;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.service.api.UserService;

/**
 * Squelette du contrôleur MVC pour la gestion des utilisateurs.
 * Sera connecté à UserManagementPanel dans InterfaceAdmin.
 */
public final class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = Objects.requireNonNull(userService, "UserService ne peut pas être null");
    }

    public List<User> listerUtilisateurs() {
        return userService.findAll();
    }

    public User consulterUtilisateur(Long idUser) {
        return userService.findById(idUser);
    }

    public User creerUtilisateur(UserCreateDTO request) {
        return userService.creerUtilisateur(request);
    }
}
