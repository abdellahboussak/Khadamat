/*
 * Projet : KHADAMAT
 * Fichier : ServiceController.java
 * Description : Endpoints /api/services : mes services, creation, modification, activation
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import com.khadamat.api.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/services")
@PreAuthorize("hasRole('PROFESSIONAL')")
public class ServiceController {

    /** Corps de PATCH /{id}/active. */
    public record ActiveRequest(@NotNull(message = "Le champ active est obligatoire") Boolean active) {
    }

    private final ServiceService serviceService;

    public ServiceController(ServiceService serviceService) {
        this.serviceService = serviceService;
    }

    @GetMapping("/mine")
    public List<ServiceResponse> mine(@AuthenticationPrincipal UserPrincipal principal) {
        return serviceService.listMine(principal.id());
    }

    @PostMapping
    public ResponseEntity<ServiceResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                  @Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceService.create(principal.id(), request));
    }

    @PutMapping("/{id}")
    public ServiceResponse update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                  @Valid @RequestBody ServiceRequest request) {
        return serviceService.update(principal.id(), id, request);
    }

    @PatchMapping("/{id}/active")
    public ServiceResponse setActive(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                     @Valid @RequestBody ActiveRequest request) {
        return serviceService.setActive(principal.id(), id, request.active());
    }
}
