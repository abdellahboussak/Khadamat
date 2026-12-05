/*
 * Projet : KHADAMAT
 * Fichier : AvailabilityController.java
 * Description : Endpoints /api/professionals/me/availability
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import com.khadamat.api.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/professionals/me/availability")
@PreAuthorize("hasRole('PROFESSIONAL')")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping
    public List<AvailabilityItem> list(@AuthenticationPrincipal UserPrincipal principal) {
        return availabilityService.list(principal.id());
    }

    @PutMapping
    public List<AvailabilityItem> replace(@AuthenticationPrincipal UserPrincipal principal,
                                          @Valid @RequestBody AvailabilityRequest request) {
        return availabilityService.replace(principal.id(), request.slots());
    }
}
