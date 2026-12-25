package ma.dentalSoft.ui.controllers;

import java.util.List;
import java.util.Objects;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.PasswordChangeDTO;
import ma.dentalSoft.dto.RoleChangeDTO;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.dto.UserStatsDTO;
import ma.dentalSoft.dto.UserUpdateDTO;
import ma.dentalSoft.service.api.UserService;

/**
 * Contrôleur MVC complet pour la gestion des utilisateurs.
 * Connecté à {@code UserManagementPanel} et au tableau de bord administrateur.
 */
public final class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = Objects.requireNonNull(userService, "UserService ne peut pas être null");
    }

    public List<User> listerUtilisateurs() {
        return userService.findAll();
    }

    public List<User> listerParRole(Role role) {
        return userService.findByRole(role);
    }

    public List<User> rechercherUtilisateurs(String query, Role roleFilter) {
        return userService.search(query, roleFilter);
    }

    public User consulterUtilisateur(Long idUser) {
        return userService.findById(idUser);
    }

    public User creerUtilisateur(UserCreateDTO request) {
        return userService.creerUtilisateur(request);
    }

    public User modifierUtilisateur(UserUpdateDTO request) {
        return userService.modifierUtilisateur(request);
    }

    public User changerRole(RoleChangeDTO request, Long currentAdminId) {
        return userService.changerRole(request, currentAdminId);
    }

    public void changerMotDePasse(PasswordChangeDTO request) {
        userService.changerMotDePasse(request);
    }

    public boolean supprimerUtilisateur(Long idUser, Long currentAdminId) {
        return userService.supprimerUtilisateur(idUser, currentAdminId);
    }

    public UserStatsDTO getStatistiques() {
        return userService.getStatistiques();
    }
}
