/*
 * Projet : KHADAMAT
 * Fichier : ForgotPasswordRequest.java
 * Description : Corps de POST /api/auth/forgot-password
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequest(
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") String email) {
}
