/*
 * Projet : KHADAMAT
 * Fichier : ReportServiceTest.java
 * Description : Tests unitaires des signalements (participant uniquement, cible automatique, notification admin)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.report;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.notification.NotificationService;
import com.khadamat.api.modules.report.ReportService.ReportResponse;
import com.khadamat.api.modules.user.Role;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportServiceTest {

    private static final Long CLIENT = 10L;
    private static final Long PRO = 20L;

    @Mock private ReportRepository reportRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notifications;

    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(reportRepository, bookingRepository, userRepository, notifications);
        Booking b = new Booking(CLIENT, PRO, 30L, 40L, LocalDateTime.of(2026, 12, 2, 10, 0), 60, null, BigDecimal.TEN);
        ReflectionTestUtils.setField(b, "id", 1L);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(b));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 5L);
            return r;
        });
        User admin = new User(Role.ADMIN, "Karim", "Admin", "admin@khadamat.ma", "0600000001", "hash");
        ReflectionTestUtils.setField(admin, "id", 1L);
        when(userRepository.findByRole(Role.ADMIN)).thenReturn(List.of(admin));
    }

    @Test
    void onlyAParticipantCanReport() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(99L, 1L, Report.Kind.REPORT, "FRAUD", null));
        assertEquals("BOOKING_NOT_FOUND", ex.getCode());
        verify(reportRepository, never()).save(any());
    }

    @Test
    void theReportedPersonIsAlwaysTheOtherParticipant() {
        service.create(CLIENT, 1L, Report.Kind.COMPLAINT, "NO_SHOW", "Il n'est pas venu");
        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        assertEquals(PRO, captor.getValue().getReportedUserId());

        service.create(PRO, 1L, Report.Kind.REPORT, "INAPPROPRIATE", null);
        verify(reportRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        assertEquals(CLIENT, captor.getAllValues().get(1).getReportedUserId());
    }

    @Test
    void adminsAreNotifiedAndNewReportsAreOpen() {
        ReportResponse r = service.create(CLIENT, 1L, Report.Kind.COMPLAINT, "BAD_QUALITY", "  Travail bâclé  ");
        assertEquals("OPEN", r.status());
        assertEquals("Travail bâclé", r.details());
        verify(notifications).notify(eq(1L), eq("REPORT_CREATED"), any(), any(), eq(1L));
    }

    @Test
    void closingARecordsTheClosureDateAndReopeningClearsIt() {
        Report report = new Report(CLIENT, 1L, PRO, Report.Kind.REPORT, "FRAUD", null);
        ReflectionTestUtils.setField(report, "id", 5L);
        when(reportRepository.findById(5L)).thenReturn(Optional.of(report));

        service.review(5L, Report.Status.CLOSED, "  Traité avec le professionnel ");
        assertNotNull(report.getClosedAt());
        assertEquals("Traité avec le professionnel", report.getAdminNote());

        service.review(5L, Report.Status.IN_REVIEW, null);
        assertNull(report.getClosedAt());
    }

    @Test
    void unknownReportIsNotFound() {
        when(reportRepository.findById(404L)).thenReturn(Optional.empty());
        assertEquals("REPORT_NOT_FOUND",
                assertThrows(BusinessException.class, () -> service.review(404L, Report.Status.CLOSED, null)).getCode());
    }
}
