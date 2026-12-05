/*
 * Projet : KHADAMAT
 * Fichier : UpdateProfileRequest.java
 * Description : Donnees modifiables du profil utilisateur
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 60) String firstName,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 60) String lastName,
        @NotBlank(message = "Le téléphone est obligatoire")
        @Pattern(regexp = PhoneUtil.REGEX, message = "Numéro de téléphone marocain invalide") String phone,
        @Pattern(regexp = "^(fr|ar)$", message = "Langue acceptée : fr ou ar") String preferredLanguage) {
}
