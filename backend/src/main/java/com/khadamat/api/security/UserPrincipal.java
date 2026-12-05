/*
 * Projet : KHADAMAT
 * Fichier : UserPrincipal.java
 * Description : Identite de l'utilisateur connecte (extraite du jeton et reverifiee en base)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.security;

import com.khadamat.api.modules.user.Role;

public record UserPrincipal(Long id, Role role, String email) {
}
