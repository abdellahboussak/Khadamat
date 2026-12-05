/*
 * Projet : KHADAMAT
 * Fichier : UpdateProfessionalRequest.java
 * Description : Corps de PUT /api/professionals/me
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.professional;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateProfessionalRequest(
        @NotBlank(message = "Le nom commercial est obligatoire") @Size(max = 100) String businessName,
        @Size(max = 2000) String bio,
        @Min(value = 0, message = "Expérience invalide") @Max(value = 60, message = "Expérience invalide") Integer experienceYears,
        @NotBlank(message = "La ville est obligatoire") @Size(max = 80) String city,
        @Size(max = 80) String district,
        @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        @Min(value = 1, message = "Rayon invalide") @Max(value = 100, message = "Rayon invalide") Integer serviceRadiusKm) {
}
