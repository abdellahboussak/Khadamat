/*
 * Projet : KHADAMAT
 * Fichier : SlotServiceTest.java
 * Description : Tests unitaires du calcul des creneaux libres (horloge fixe)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.catalog.ServiceOffer;
import com.khadamat.api.modules.catalog.ServiceRepository;
import com.khadamat.api.modules.professional.ProfessionalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SlotServiceTest {

    // Mardi 1er decembre 2026, 10:00 (UTC)
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);       // mardi = 2
    private static final LocalDate TOMORROW = TODAY.plusDays(1);            // mercredi = 3

    @Mock
    private ServiceRepository serviceRepository;
    @Mock
    private AvailabilityRepository availabilityRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private ProfessionalService professionalService;

    private SlotService slotService;

    @BeforeEach
    void setUp() {
        slotService = new SlotService(serviceRepository, availabilityRepository, bookingRepository, professionalService, CLOCK);
    }

    @Test
    void generatesSlotsEveryThirtyMinutesThatFitTheServiceDuration() {
        service(5L, 1L, 60, true);
        window(1L, 3, "09:00", "12:00");
        assertEquals(List.of("09:00", "09:30", "10:00", "10:30", "11:00"), slotService.freeSlots(1L, TOMORROW, 5L));
    }

    @Test
    void longerServiceLeavesFewerSlots() {
        service(5L, 1L, 90, true);
        window(1L, 3, "09:00", "12:00");
        assertEquals(List.of("09:00", "09:30", "10:00", "10:30"), slotService.freeSlots(1L, TOMORROW, 5L));
    }

    @Test
    void handlesTwoWindowsInTheSameDay() {
        service(5L, 1L, 60, true);
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekOrderByStartTimeAsc(1L, 3)).thenReturn(List.of(
                new Availability(1L, 3, LocalTime.of(9, 0), LocalTime.of(11, 0)),
                new Availability(1L, 3, LocalTime.of(14, 0), LocalTime.of(16, 0))));
        assertEquals(List.of("09:00", "09:30", "10:00", "14:00", "14:30", "15:00"),
                slotService.freeSlots(1L, TOMORROW, 5L));
    }

    @Test
    void todayOnlyOffersSlotsAfterOneHourNotice() {
        service(5L, 1L, 60, true);
        window(1L, 2, "09:00", "13:00");
        // Il est 10:00 : le premier creneau possible est 11:00.
        assertEquals(List.of("11:00", "11:30", "12:00"), slotService.freeSlots(1L, TODAY, 5L));
    }

    @Test
    void anAcceptedBookingRemovesEveryOverlappingSlot() {
        service(5L, 1L, 60, true);
        window(1L, 3, "09:00", "12:00");
        // Intervention acceptee de 10:00 a 11:00 : 09:30, 10:00 et 10:30 chevauchent ; 09:00 et 11:00 restent libres.
        when(bookingRepository.findOverlapping(eq(1L), any(), any(), any())).thenReturn(List.of(
                new Booking(10L, 1L, 5L, 40L, LocalDateTime.of(2026, 12, 2, 10, 0), 60, null, BigDecimal.TEN)));
        assertEquals(List.of("09:00", "11:00"), slotService.freeSlots(1L, TOMORROW, 5L));
    }

    @Test
    void noSlotsOnADayWithoutAvailability() {
        service(5L, 1L, 60, true);
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekOrderByStartTimeAsc(1L, 3)).thenReturn(List.of());
        assertTrue(slotService.freeSlots(1L, TOMORROW, 5L).isEmpty());
    }

    @Test
    void pastDateHasNoSlots() {
        service(5L, 1L, 60, true);
        assertTrue(slotService.freeSlots(1L, TODAY.minusDays(1), 5L).isEmpty());
    }

    @Test
    void dateMoreThanSixtyDaysAheadIsRejected() {
        service(5L, 1L, 60, true);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> slotService.freeSlots(1L, TODAY.plusDays(61), 5L));
        assertEquals("DATE_TOO_FAR", ex.getCode());
    }

    @Test
    void serviceOfAnotherProfessionalIsNotFound() {
        service(5L, 2L, 60, true);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> slotService.freeSlots(1L, TOMORROW, 5L));
        assertEquals("SERVICE_NOT_FOUND", ex.getCode());
    }

    @Test
    void inactiveServiceIsNotFound() {
        service(5L, 1L, 60, false);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> slotService.freeSlots(1L, TOMORROW, 5L));
        assertEquals("SERVICE_NOT_FOUND", ex.getCode());
    }

    private void service(Long id, Long professionalId, int duration, boolean active) {
        ServiceOffer offer = new ServiceOffer(professionalId, 1, "Service", null,
                BigDecimal.TEN, null, duration);
        offer.setActive(active);
        when(serviceRepository.findById(id)).thenReturn(Optional.of(offer));
    }

    private void window(Long professionalId, int day, String start, String end) {
        when(availabilityRepository.findByProfessionalIdAndDayOfWeekOrderByStartTimeAsc(professionalId, day))
                .thenReturn(List.of(new Availability(professionalId, day, LocalTime.parse(start), LocalTime.parse(end))));
    }
}
