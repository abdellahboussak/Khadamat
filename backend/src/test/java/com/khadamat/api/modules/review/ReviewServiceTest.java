/*
 * Projet : KHADAMAT
 * Fichier : ReviewServiceTest.java
 * Description : Tests unitaires des regles d'evaluation (termine, une seule fois, moyenne)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.review;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.booking.BookingStatus;
import com.khadamat.api.modules.notification.NotificationService;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.review.ReviewDtos.ReviewRequest;
import com.khadamat.api.modules.review.ReviewDtos.ReviewResponse;
import com.khadamat.api.modules.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewServiceTest {

    private static final Long CLIENT = 10L;
    private static final Long PRO = 20L;

    @Mock private ReviewRepository reviewRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private ProfessionalRepository professionalRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notifications;

    private ReviewService service;

    @BeforeEach
    void setUp() {
        service = new ReviewService(reviewRepository, bookingRepository, professionalRepository, userRepository,
                notifications);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 5L);
            return r;
        });
    }

    @Test
    void cannotReviewABookingThatIsNotCompleted() {
        booking(BookingStatus.ACCEPTED);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(CLIENT, new ReviewRequest(1L, 5, null)));
        assertEquals("BOOKING_NOT_COMPLETED", ex.getCode());
        verify(reviewRepository, never()).saveAndFlush(any());
    }

    @Test
    void cannotReviewSomeoneElsesBooking() {
        booking(BookingStatus.COMPLETED);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(99L, new ReviewRequest(1L, 5, null)));
        assertEquals("BOOKING_NOT_FOUND", ex.getCode());
    }

    @Test
    void cannotReviewTwice() {
        booking(BookingStatus.COMPLETED);
        when(reviewRepository.existsByBookingId(1L)).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(CLIENT, new ReviewRequest(1L, 4, null)));
        assertEquals("REVIEW_ALREADY_EXISTS", ex.getCode());
    }

    @Test
    void aConcurrentDuplicateIsStoppedByTheDatabaseConstraint() {
        booking(BookingStatus.COMPLETED);
        when(reviewRepository.saveAndFlush(any(Review.class))).thenThrow(new DataIntegrityViolationException("dup"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(CLIENT, new ReviewRequest(1L, 4, null)));
        assertEquals("REVIEW_ALREADY_EXISTS", ex.getCode());
    }

    @Test
    void reviewUpdatesTheProfessionalAverageAndNotifiesThem() {
        booking(BookingStatus.COMPLETED);
        Professional professional = new Professional(PRO, "Plomberie", "Casablanca");
        when(professionalRepository.findForUpdate(PRO)).thenReturn(Optional.of(professional));
        // 3 avis, moyenne 4.3333 -> arrondie a 4.33
        when(reviewRepository.statsOf(PRO)).thenReturn(Collections.singletonList(new Object[]{3L, 4.3333}));

        ReviewResponse response = service.create(CLIENT, new ReviewRequest(1L, 5, "  Rapide et propre.  "));

        assertEquals(5, response.rating());
        assertEquals("Rapide et propre.", response.comment());
        assertEquals(3, professional.getRatingCount());
        assertEquals(0, new BigDecimal("4.33").compareTo(professional.getRatingAvg()));
        verify(notifications).notify(eq(PRO), eq("REVIEW_RECEIVED"), any(), any(), anyLong());
    }

    private void booking(BookingStatus status) {
        Booking booking = new Booking(CLIENT, PRO, 30L, 40L, LocalDateTime.of(2026, 12, 2, 10, 0), 60, null, BigDecimal.TEN);
        ReflectionTestUtils.setField(booking, "id", 1L);
        booking.setStatus(status);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
    }
}
