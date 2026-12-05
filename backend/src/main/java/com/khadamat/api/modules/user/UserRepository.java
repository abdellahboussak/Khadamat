/*
 * Projet : KHADAMAT
 * Fichier : UserRepository.java
 * Description : Acces base de donnees pour les utilisateurs
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    List<User> findByRole(Role role);
}
