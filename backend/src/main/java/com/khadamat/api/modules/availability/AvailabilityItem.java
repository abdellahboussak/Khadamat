/*
 * Projet : KHADAMAT
 * Fichier : AvailabilityItem.java
 * Description : Plage de disponibilite (entree et sortie de l'API)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record AvailabilityItem(
        @Min(value = 1, message = "Jour invalide (1 = lundi, 7 = dimanche)")
        @Max(value = 7, message = "Jour invalide (1 = lundi, 7 = dimanche)") int dayOfWeek,
        @NotNull(message = "L'heure de début est obligatoire") LocalTime startTime,
        @NotNull(message = "L'heure de fin est obligatoire") LocalTime endTime) {
}
