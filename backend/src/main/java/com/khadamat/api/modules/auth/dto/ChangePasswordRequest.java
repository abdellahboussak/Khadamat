/*
 * Projet : KHADAMAT
 * Fichier : ChangePasswordRequest.java
 * Description : Corps de PUT /api/users/me/password
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "L'ancien mot de passe est obligatoire") String oldPassword,
        @NotBlank(message = "Le nouveau mot de passe est obligatoire")
        @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères") String newPassword) {
}
