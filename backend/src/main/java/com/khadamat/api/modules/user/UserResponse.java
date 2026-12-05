/*
 * Projet : KHADAMAT
 * Fichier : UserResponse.java
 * Description : Representation publique d'un utilisateur (sans mot de passe)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.user;

public record UserResponse(
        Long id,
        Role role,
        String firstName,
        String lastName,
        String email,
        String phone,
        String preferredLanguage) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getRole(), u.getFirstName(), u.getLastName(),
                u.getEmail(), u.getPhone(), u.getPreferredLanguage());
    }
}
