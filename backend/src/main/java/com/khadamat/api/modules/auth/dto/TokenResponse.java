/*
 * Projet : KHADAMAT
 * Fichier : TokenResponse.java
 * Description : Reponse de connexion et de rafraichissement
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth.dto;

import com.khadamat.api.modules.user.UserResponse;

public record TokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserResponse user) {
}
