/*
 * Projet : KHADAMAT
 * Fichier : ReviewDtos.java
 * Description : Objets d'entree et de sortie de l'API des evaluations
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ReviewDtos {

    private ReviewDtos() {
    }

    public record ReviewRequest(
            @NotNull(message = "La réservation est obligatoire") Long bookingId,
            @NotNull(message = "La note est obligatoire")
            @Min(value = 1, message = "La note va de 1 à 5") @Max(value = 5, message = "La note va de 1 à 5") Integer rating,
            @Size(max = 500, message = "Commentaire : 500 caractères maximum") String comment) {
    }

    public record ReviewResponse(Long id, Long bookingId, int rating, String comment, String authorName,
                                 LocalDateTime createdAt) {
    }
}
