/*
 * Projet : KHADAMAT
 * Fichier : RegisterRequest.java
 * Description : Corps de POST /api/auth/register
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth.dto;

import com.khadamat.api.modules.user.PhoneUtil;
import com.khadamat.api.modules.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * businessName et city ne servent qu'aux professionnels (city obligatoire pour eux,
 * businessName vaut par defaut "prenom nom").
 */
public record RegisterRequest(
        @NotNull(message = "Le type de compte est obligatoire") Role role,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 60) String firstName,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 60) String lastName,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") @Size(max = 150) String email,
        @NotBlank(message = "Le téléphone est obligatoire")
        @Pattern(regexp = PhoneUtil.REGEX, message = "Numéro de téléphone marocain invalide") String phone,
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères") String password,
        @Size(max = 100) String businessName,
        @Size(max = 80) String city) {
}
