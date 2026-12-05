/*
 * Projet : KHADAMAT
 * Fichier : AdminReportController.java
 * Description : Endpoints /api/admin/reports (reserves au role ADMIN, pour l'application de bureau)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.admin;

import com.khadamat.api.common.PageResponse;
import com.khadamat.api.modules.report.Report;
import com.khadamat.api.modules.report.ReportService;
import com.khadamat.api.modules.report.ReportService.ReportResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    public record ReviewRequest(@NotNull(message = "Le statut est obligatoire") Report.Status status,
                                @Size(max = 500) String adminNote) {
    }

    private final ReportService reportService;

    public AdminReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public PageResponse<ReportResponse> list(@RequestParam(required = false) Report.Status status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return reportService.list(status, page, size);
    }

    @PatchMapping("/{id}")
    public ReportResponse review(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        return reportService.review(id, request.status(), request.adminNote());
    }
}
