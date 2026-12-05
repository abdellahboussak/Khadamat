/*
 * Projet : KHADAMAT
 * Fichier : AvailabilityRequest.java
 * Description : Corps de PUT /api/professionals/me/availability
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AvailabilityRequest(@NotNull(message = "La liste est obligatoire") @Valid List<AvailabilityItem> slots) {
}
