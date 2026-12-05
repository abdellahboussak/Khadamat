/*
 * Projet : KHADAMAT
 * Fichier : ReportService.java
 * Description : Signalements et reclamations : creation par un participant d'une reservation, traitement par l'administrateur
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.report;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.common.PageResponse;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.notification.NotificationService;
import com.khadamat.api.modules.user.Role;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReportService {

    public record ReportResponse(Long id, Long bookingId, String kind, String reason, String details, String status,
                                 String adminNote, String reporterName, String reportedName,
                                 LocalDateTime createdAt, LocalDateTime closedAt) {
    }

    private final ReportRepository reportRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notifications;

    public ReportService(ReportRepository reportRepository, BookingRepository bookingRepository,
                         UserRepository userRepository, NotificationService notifications) {
        this.reportRepository = reportRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
    }

    /** Le signalement vise toujours l'autre participant de la reservation : on ne peut pas viser n'importe qui. */
    @Transactional
    public ReportResponse create(Long reporterId, Long bookingId, Report.Kind kind, String reason, String details) {
        Booking booking = bookingRepository.findById(bookingId)
                .filter(b -> b.getClientId().equals(reporterId) || b.getProfessionalId().equals(reporterId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Réservation introuvable."));
        Long reported = booking.getClientId().equals(reporterId) ? booking.getProfessionalId() : booking.getClientId();
        String clean = details == null || details.isBlank() ? null : details.trim();

        Report report = reportRepository.save(new Report(reporterId, bookingId, reported, kind, reason, clean));
        for (User admin : userRepository.findByRole(Role.ADMIN)) {
            notifications.notify(admin.getId(), "REPORT_CREATED", "Nouveau signalement",
                    "Signalement « " + reason + " » sur la réservation n° " + bookingId + ".", bookingId);
        }
        return toResponse(report);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> list(Report.Status status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Report> result = status == null ? reportRepository.findAll(pageable)
                : reportRepository.findByStatus(status, pageable);
        return PageResponse.from(result, this::toResponse);
    }

    @Transactional
    public ReportResponse review(Long reportId, Report.Status status, String adminNote) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND",
                        "Signalement introuvable."));
        report.review(status, adminNote == null || adminNote.isBlank() ? null : adminNote.trim());
        return toResponse(reportRepository.save(report));
    }

    private ReportResponse toResponse(Report r) {
        return new ReportResponse(r.getId(), r.getBookingId(), r.getKind().name(), r.getReason(), r.getDetails(),
                r.getStatus().name(), r.getAdminNote(), name(r.getReporterId()), name(r.getReportedUserId()),
                r.getCreatedAt(), r.getClosedAt());
    }

    private String name(Long userId) {
        return userId == null ? "" : userRepository.findById(userId)
                .map(u -> u.getFirstName() + " " + u.getLastName()).orElse("");
    }
}
