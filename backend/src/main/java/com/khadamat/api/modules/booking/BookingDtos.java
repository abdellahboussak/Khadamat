/*
 * Projet : KHADAMAT
 * Fichier : BookingDtos.java
 * Description : Objets d'entree et de sortie de l'API des reservations
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record AddressInput(
            @NotBlank(message = "L'adresse est obligatoire") @Size(max = 200) String line1,
            @Size(max = 80) String district,
            @NotBlank(message = "La ville est obligatoire") @Size(max = 80) String city) {
    }

    public record BookingCreateRequest(
            @NotNull(message = "Le professionnel est obligatoire") Long professionalId,
            @NotNull(message = "Le service est obligatoire") Long serviceId,
            @NotNull(message = "La date est obligatoire") LocalDate date,
            @NotNull(message = "L'heure est obligatoire") LocalTime time,
            @Size(max = 2000) String description,
            @NotNull(message = "L'adresse est obligatoire") @Valid AddressInput address) {
    }

    public record AcceptRequest(
            @NotNull(message = "Le prix final est obligatoire")
            @DecimalMin(value = "0.01", message = "Le prix final doit être positif") BigDecimal finalPrice) {
    }

    public record ReasonRequest(@Size(max = 255) String reason) {
    }

    public record StartRequest(
            @NotBlank(message = "Le code PIN est obligatoire")
            @Pattern(regexp = "^[0-9]{4}$", message = "Le code PIN contient 4 chiffres") String pin) {
    }

    public record BookingResponse(
            Long id,
            BookingStatus status,
            Long serviceId,
            String serviceTitle,
            Long professionalId,
            Long clientId,
            String counterpartName,
            String counterpartPhone,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            int durationMinutes,
            String address,
            String description,
            BigDecimal estimatedPrice,
            BigDecimal finalPrice,
            String startPin,
            String cancelReason,
            BookingActor cancelledBy,
            LocalDateTime createdAt,
            boolean canReview,
            String priceVerdict) {
    }
}
