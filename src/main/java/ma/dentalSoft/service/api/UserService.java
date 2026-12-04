package ma.dentalSoft.service.api;

import java.util.List;
import java.util.Optional;
import ma.dentalSoft.domain.User;
import ma.dentalSoft.dto.UserCreateDTO;

/**
 * Contrat de la couche Service pour le module Gestion des Utilisateurs.
 */
public interface UserService {

    List<User> findAll();

    User findById(Long idUser);

    Optional<User> findByEmail(String email);

    User creerUtilisateur(UserCreateDTO request);
}
