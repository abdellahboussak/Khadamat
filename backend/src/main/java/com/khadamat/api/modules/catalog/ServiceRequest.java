/*
 * Projet : KHADAMAT
 * Fichier : ServiceRequest.java
 * Description : Corps de creation et de modification d'un service
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ServiceRequest(
        @NotNull(message = "La catégorie est obligatoire") Integer categoryId,
        @NotBlank(message = "Le titre est obligatoire") @Size(max = 120) String title,
        @Size(max = 2000) String description,
        @NotNull(message = "Le prix minimum est obligatoire")
        @DecimalMin(value = "0.0", message = "Le prix doit être positif") BigDecimal priceMin,
        @DecimalMin(value = "0.0", message = "Le prix doit être positif") BigDecimal priceMax,
        @NotNull(message = "La durée est obligatoire")
        @Min(value = 15, message = "Durée minimale : 15 minutes")
        @Max(value = 720, message = "Durée maximale : 720 minutes") Integer durationMinutes) {
}
