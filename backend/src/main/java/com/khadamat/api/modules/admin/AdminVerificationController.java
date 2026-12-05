/*
 * Projet : KHADAMAT
 * Fichier : AdminVerificationController.java
 * Description : Endpoints /api/admin/verifications (reserves au role ADMIN)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.admin;

import com.khadamat.api.modules.professional.VerificationDtos.PendingVerificationResponse;
import com.khadamat.api.modules.professional.VerificationDtos.RejectRequest;
import com.khadamat.api.modules.professional.VerificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Double protection : SecurityConfig (/api/admin/** -> ADMIN) et @PreAuthorize. */
@RestController
@RequestMapping("/api/admin/verifications")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVerificationController {

    private final VerificationService verificationService;

    public AdminVerificationController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @GetMapping
    public List<PendingVerificationResponse> pending() {
        return verificationService.listPending();
    }

    @PatchMapping("/{professionalId}/approve")
    public ResponseEntity<Void> approve(@PathVariable Long professionalId) {
        verificationService.approve(professionalId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{professionalId}/reject")
    public ResponseEntity<Void> reject(@PathVariable Long professionalId, @Valid @RequestBody RejectRequest request) {
        verificationService.reject(professionalId, request.note());
        return ResponseEntity.noContent().build();
    }
}
