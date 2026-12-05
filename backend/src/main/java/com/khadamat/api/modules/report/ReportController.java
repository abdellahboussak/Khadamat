/*
 * Projet : KHADAMAT
 * Fichier : ReportController.java
 * Description : Endpoint POST /api/reports : signaler un probleme sur une reservation
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.report;

import com.khadamat.api.modules.report.ReportService.ReportResponse;
import com.khadamat.api.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('CLIENT','PROFESSIONAL')")
public class ReportController {

    public record CreateRequest(
            @NotNull(message = "La réservation est obligatoire") Long bookingId,
            @NotNull(message = "Le type est obligatoire") Report.Kind kind,
            @NotNull @Pattern(regexp = "^(NO_SHOW|BAD_QUALITY|PRICE_DISPUTE|INAPPROPRIATE|FRAUD|OTHER)$",
                    message = "Motif invalide") String reason,
            @Size(max = 1000) String details) {
    }

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                 @Valid @RequestBody CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportService.create(principal.id(),
                request.bookingId(), request.kind(), request.reason(), request.details()));
    }
}
