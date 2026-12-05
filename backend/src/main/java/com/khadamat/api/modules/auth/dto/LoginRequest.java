/*
 * Projet : KHADAMAT
 * Fichier : LoginRequest.java
 * Description : Corps de POST /api/auth/login
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "L'email est obligatoire") String email,
        @NotBlank(message = "Le mot de passe est obligatoire") String password) {
}
