/*
 * Projet : KHADAMAT
 * Fichier : ResetPasswordRequest.java
 * Description : Corps de POST /api/auth/reset-password
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "Le jeton est obligatoire") String token,
        @NotBlank(message = "Le nouveau mot de passe est obligatoire")
        @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères") String newPassword) {
}
