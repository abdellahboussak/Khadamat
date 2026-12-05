/*
 * Projet : KHADAMAT
 * Fichier : VerificationDtos.java
 * Description : Objets de la verification des professionnels (CIN)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.professional;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class VerificationDtos {

    private VerificationDtos() {
    }

    public record VerificationRequest(@NotBlank(message = "La CIN est obligatoire") @Size(max = 12) String cin) {
    }

    public record RejectRequest(
            @NotBlank(message = "Le motif du refus est obligatoire") @Size(max = 255) String note) {
    }

    /** Vue de l'administrateur : la CIN est dechiffree uniquement pour la verification. */
    public record PendingVerificationResponse(Long professionalId, String firstName, String lastName,
                                              String businessName, String city, String phone, String email,
                                              String cin) {
    }
}
