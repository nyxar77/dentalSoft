package ma.dentalSoft.service.api;

import java.util.List;
import java.util.Optional;
import ma.dentalSoft.domain.Role;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.PasswordChangeDTO;
import ma.dentalSoft.dto.RoleChangeDTO;
import ma.dentalSoft.dto.UserCreateDTO;
import ma.dentalSoft.dto.UserStatsDTO;
import ma.dentalSoft.dto.UserUpdateDTO;

/**
 * Contrat de la couche Service pour le module Gestion des Utilisateurs.
 */
public interface UserService {

    List<User> findAll();

    List<User> findByRole(Role role);

    List<User> search(String query, Role roleFilter);

    User findById(Long idUser);

    Optional<User> findByEmail(String email);

    User creerUtilisateur(UserCreateDTO request);

    User modifierUtilisateur(UserUpdateDTO request);

    User changerRole(RoleChangeDTO request, Long currentAdminId);

    void changerMotDePasse(PasswordChangeDTO request);

    boolean supprimerUtilisateur(Long idUser, Long currentAdminId);

    UserStatsDTO getStatistiques();
}
