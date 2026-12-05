/*
 * Projet : KHADAMAT
 * Fichier : RefreshRequest.java
 * Description : Corps de /api/auth/refresh et /api/auth/logout
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(@NotBlank(message = "Le refresh token est obligatoire") String refreshToken) {
}
