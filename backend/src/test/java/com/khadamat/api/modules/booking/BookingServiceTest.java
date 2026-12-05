/*
 * Projet : KHADAMAT
 * Fichier : BookingServiceTest.java
 * Description : Tests unitaires des regles de reservation (horloge fixe, Mockito, sans base de donnees)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.availability.SlotService;
import com.khadamat.api.modules.booking.BookingDtos.AcceptRequest;
import com.khadamat.api.modules.booking.BookingDtos.AddressInput;
import com.khadamat.api.modules.booking.BookingDtos.BookingCreateRequest;
import com.khadamat.api.modules.booking.BookingDtos.BookingResponse;
import com.khadamat.api.modules.catalog.ServiceOffer;
import com.khadamat.api.modules.matching.PriceBenchmarkService;
import com.khadamat.api.modules.catalog.ServiceRepository;
import com.khadamat.api.modules.notification.NotificationService;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.professional.ProfessionalService;
import com.khadamat.api.modules.review.ReviewRepository;
import com.khadamat.api.modules.user.Address;
import com.khadamat.api.modules.user.AddressRepository;
import com.khadamat.api.modules.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingServiceTest {

    private static final Long CLIENT = 10L;
    private static final Long PRO = 20L;
    private static final Long STRANGER = 99L;
    // Mardi 1er decembre 2026, 10:00 (UTC)
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime TOMORROW_10 = LocalDateTime.of(2026, 12, 2, 10, 0);
    private static final LocalDateTime TODAY_15 = LocalDateTime.of(2026, 12, 1, 15, 0);

    @Mock private BookingRepository bookingRepository;
    @Mock private BookingStatusHistoryRepository historyRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private ServiceRepository serviceRepository;
    @Mock private ProfessionalRepository professionalRepository;
    @Mock private ProfessionalService professionalService;
    @Mock private SlotService slotService;
    @Mock private UserRepository userRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private PriceBenchmarkService priceBenchmark;
    @Mock private NotificationService notifications;

    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, historyRepository, addressRepository, serviceRepository,
                professionalRepository, professionalService, slotService, userRepository, reviewRepository,
                priceBenchmark, notifications, CLOCK);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            if (b.getId() == null) {
                ReflectionTestUtils.setField(b, "id", 1L);
            }
            return b;
        });
        when(addressRepository.save(any(Address.class))).thenAnswer(inv -> {
            Address a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 7L);
            return a;
        });
    }

    // ------------------------------------------------------------ creation

    @Test
    void createRejectsASlotThatIsNotFree() {
        offerService(true);
        when(slotService.freeSlots(eq(PRO), any(LocalDate.class), eq(30L))).thenReturn(List.of("09:00", "11:00"));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(CLIENT, request("10:00")));
        assertEquals("SLOT_UNAVAILABLE", ex.getCode());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createRejectsAnInactiveOrForeignService() {
        offerService(false);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(CLIENT, request("10:00")));
        assertEquals("SERVICE_NOT_FOUND", ex.getCode());
    }

    @Test
    void createRejectsADuplicatePendingRequest() {
        offerService(true);
        when(slotService.freeSlots(eq(PRO), any(LocalDate.class), eq(30L))).thenReturn(List.of("10:00"));
        when(bookingRepository.existsByClientIdAndProfessionalIdAndScheduledStartAndStatus(
                CLIENT, PRO, TOMORROW_10, BookingStatus.PENDING)).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(CLIENT, request("10:00")));
        assertEquals("BOOKING_ALREADY_EXISTS", ex.getCode());
    }

    @Test
    void createStoresAPendingBookingAndNotifiesTheProfessional() {
        offerService(true);
        when(slotService.freeSlots(eq(PRO), any(LocalDate.class), eq(30L))).thenReturn(List.of("10:00"));

        BookingResponse response = service.create(CLIENT, request("10:00"));

        assertEquals(BookingStatus.PENDING, response.status());
        assertEquals(TOMORROW_10, response.scheduledStart());
        assertEquals(TOMORROW_10.plusMinutes(60), response.scheduledEnd());
        assertEquals(0, new BigDecimal("150").compareTo(response.estimatedPrice()));
        assertNull(response.finalPrice());
        assertNull(response.startPin());
        verify(notifications).notify(eq(PRO), eq("BOOKING_CREATED"), any(), any(), anyLong());
        verify(historyRepository).save(any(BookingStatusHistory.class));
    }

    // ------------------------------------------------------------ acceptation

    @Test
    void acceptSetsPriceAndGeneratesAFourDigitPin() {
        Booking booking = booking(BookingStatus.PENDING, TOMORROW_10);
        BookingResponse response = service.accept(PRO, 1L, new AcceptRequest(new BigDecimal("180")));

        assertEquals(BookingStatus.ACCEPTED, booking.getStatus());
        assertEquals(0, new BigDecimal("180").compareTo(booking.getFinalPrice()));
        assertTrue(booking.getStartPin().matches("^[0-9]{4}$"));
        assertNull(response.startPin(), "le professionnel ne doit jamais recevoir le PIN");
        verify(notifications).notify(eq(CLIENT), eq("BOOKING_ACCEPTED"), any(), any(), anyLong());
    }

    @Test
    void clientSeesThePinOnlyWhileAccepted() {
        Booking booking = booking(BookingStatus.ACCEPTED, TOMORROW_10);
        booking.setStartPin("4821");
        assertEquals("4821", service.get(CLIENT, 1L).startPin());
        assertNull(service.get(PRO, 1L).startPin());
    }

    @Test
    void acceptRefusesAnOverlappingAcceptedBooking() {
        Booking booking = booking(BookingStatus.PENDING, TOMORROW_10);
        when(bookingRepository.findOverlapping(eq(PRO), any(), any(), any()))
                .thenReturn(List.of(booking(BookingStatus.ACCEPTED, TOMORROW_10)));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.accept(PRO, 1L, new AcceptRequest(BigDecimal.TEN)));
        assertEquals("SLOT_UNAVAILABLE", ex.getCode());
        assertEquals(BookingStatus.PENDING, booking.getStatus());
    }

    @Test
    void acceptRefusesAPastAppointment() {
        booking(BookingStatus.PENDING, LocalDateTime.of(2026, 12, 1, 9, 0));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.accept(PRO, 1L, new AcceptRequest(BigDecimal.TEN)));
        assertEquals("BOOKING_IN_THE_PAST", ex.getCode());
    }

    @Test
    void anotherProfessionalCannotAcceptAndSeesNotFound() {
        booking(BookingStatus.PENDING, TOMORROW_10);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.accept(STRANGER, 1L, new AcceptRequest(BigDecimal.TEN)));
        assertEquals("BOOKING_NOT_FOUND", ex.getCode());
        assertEquals(404, ex.getStatus().value());
    }

    @Test
    void acceptingTwiceIsAnInvalidTransition() {
        booking(BookingStatus.ACCEPTED, TOMORROW_10);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.accept(PRO, 1L, new AcceptRequest(BigDecimal.TEN)));
        assertEquals("INVALID_STATUS_TRANSITION", ex.getCode());
    }

    @Test
    void rejectMovesToRejectedAndNotifiesTheClient() {
        Booking booking = booking(BookingStatus.PENDING, TOMORROW_10);
        service.reject(PRO, 1L, "Indisponible");
        assertEquals(BookingStatus.REJECTED, booking.getStatus());
        verify(notifications).notify(eq(CLIENT), eq("BOOKING_REJECTED"), any(), any(), anyLong());
    }

    // ------------------------------------------------------------ annulation

    @Test
    void clientCanCancelAPendingRequestWithoutReason() {
        Booking booking = booking(BookingStatus.PENDING, TOMORROW_10);
        service.cancel(CLIENT, 1L, null);
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals(BookingActor.CLIENT, booking.getCancelledBy());
        verify(notifications).notify(eq(PRO), eq("BOOKING_CANCELLED"), any(), any(), anyLong());
    }

    @Test
    void cancellingAnAcceptedBookingRequiresAReason() {
        Booking booking = booking(BookingStatus.ACCEPTED, TOMORROW_10);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.cancel(CLIENT, 1L, "  "));
        assertEquals("REASON_REQUIRED", ex.getCode());
        assertEquals(BookingStatus.ACCEPTED, booking.getStatus());
    }

    @Test
    void professionalCanCancelAnAcceptedBookingWithAReason() {
        Booking booking = booking(BookingStatus.ACCEPTED, TOMORROW_10);
        service.cancel(PRO, 1L, "Panne de véhicule");
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals(BookingActor.PROFESSIONAL, booking.getCancelledBy());
        verify(notifications).notify(eq(CLIENT), eq("BOOKING_CANCELLED"), any(), any(), anyLong());
    }

    @Test
    void professionalCannotCancelAPendingRequestTheyShouldRejectInstead() {
        booking(BookingStatus.PENDING, TOMORROW_10);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.cancel(PRO, 1L, "x"));
        assertEquals("INVALID_STATUS_TRANSITION", ex.getCode());
    }

    @Test
    void cannotCancelACompletedBookingNorSomeoneElsesBooking() {
        booking(BookingStatus.COMPLETED, TOMORROW_10);
        assertEquals("INVALID_STATUS_TRANSITION",
                assertThrows(BusinessException.class, () -> service.cancel(CLIENT, 1L, "x")).getCode());
        assertEquals("BOOKING_NOT_FOUND",
                assertThrows(BusinessException.class, () -> service.cancel(STRANGER, 1L, "x")).getCode());
    }

    // ------------------------------------------------------------ PIN et fin

    @Test
    void startWithTheRightPinMovesToInProgressAndClearsThePin() {
        Booking booking = booking(BookingStatus.ACCEPTED, TODAY_15);
        booking.setStartPin("4821");
        service.start(PRO, 1L, "4821");
        assertEquals(BookingStatus.IN_PROGRESS, booking.getStatus());
        assertNull(booking.getStartPin());
    }

    @Test
    void startWithAWrongPinCountsTheAttempt() {
        Booking booking = booking(BookingStatus.ACCEPTED, TODAY_15);
        booking.setStartPin("4821");
        BusinessException ex = assertThrows(BusinessException.class, () -> service.start(PRO, 1L, "0000"));
        assertEquals("INVALID_PIN", ex.getCode());
        assertEquals(1, booking.getPinAttempts());
        assertEquals(BookingStatus.ACCEPTED, booking.getStatus());
    }

    @Test
    void afterFiveWrongPinsEvenTheRightPinIsRefused() {
        Booking booking = booking(BookingStatus.ACCEPTED, TODAY_15);
        booking.setStartPin("4821");
        for (int i = 0; i < BookingService.MAX_PIN_ATTEMPTS; i++) {
            assertEquals("INVALID_PIN", assertThrows(BusinessException.class,
                    () -> service.start(PRO, 1L, "0000")).getCode());
        }
        BusinessException locked = assertThrows(BusinessException.class, () -> service.start(PRO, 1L, "4821"));
        assertEquals("PIN_LOCKED", locked.getCode());
        assertEquals(429, locked.getStatus().value());
    }

    @Test
    void startIsOnlyPossibleOnTheDayOfTheAppointment() {
        Booking booking = booking(BookingStatus.ACCEPTED, TOMORROW_10);
        booking.setStartPin("4821");
        BusinessException ex = assertThrows(BusinessException.class, () -> service.start(PRO, 1L, "4821"));
        assertEquals("NOT_TODAY", ex.getCode());
    }

    @Test
    void startRequiresAnAcceptedBooking() {
        booking(BookingStatus.PENDING, TODAY_15);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.start(PRO, 1L, "4821"));
        assertEquals("INVALID_STATUS_TRANSITION", ex.getCode());
    }

    @Test
    void completeFromInProgressCountsAnIntervention() {
        Booking booking = booking(BookingStatus.IN_PROGRESS, TODAY_15);
        Professional professional = new Professional(PRO, "Plomberie", "Casablanca");
        when(professionalRepository.findForUpdate(PRO)).thenReturn(Optional.of(professional));

        service.complete(PRO, 1L);

        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(1, professional.getCompletedCount());
        verify(notifications).notify(eq(CLIENT), eq("BOOKING_COMPLETED"), any(), any(), anyLong());
    }

    @Test
    void cannotCompleteABookingThatWasNeverStarted() {
        booking(BookingStatus.ACCEPTED, TODAY_15);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.complete(PRO, 1L));
        assertEquals("INVALID_STATUS_TRANSITION", ex.getCode());
    }

    // ------------------------------------------------------------ expiration

    @Test
    void staleRequestsAreCancelledBySystemAndTheClientIsTold() {
        Booking old = booking(BookingStatus.PENDING, TOMORROW_10);
        when(bookingRepository.findByStatusAndCreatedAtBefore(eq(BookingStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(old));
        when(bookingRepository.findByStatusAndScheduledStartBefore(eq(BookingStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(old)); // meme reservation : ne doit etre comptee qu'une fois

        int count = service.expireStale();

        assertEquals(1, count);
        assertEquals(BookingStatus.CANCELLED, old.getStatus());
        assertEquals(BookingActor.SYSTEM, old.getCancelledBy());
        assertNotNull(old.getCancelReason());
        verify(notifications).notify(eq(CLIENT), eq("BOOKING_EXPIRED"), any(), any(), anyLong());
    }

    // ------------------------------------------------------------ utilitaires

    private Booking booking(BookingStatus status, LocalDateTime start) {
        Booking booking = new Booking(CLIENT, PRO, 30L, 40L, start, 60, null, new BigDecimal("150"));
        ReflectionTestUtils.setField(booking, "id", 1L);
        booking.setStatus(status);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        return booking;
    }

    private void offerService(boolean active) {
        ServiceOffer offer = new ServiceOffer(PRO, 1, "Réparation de fuite", null, new BigDecimal("150"), null, 60);
        ReflectionTestUtils.setField(offer, "id", 30L);
        offer.setActive(active);
        when(serviceRepository.findById(30L)).thenReturn(Optional.of(offer));
    }

    private BookingCreateRequest request(String time) {
        return new BookingCreateRequest(PRO, 30L, LocalDate.of(2026, 12, 2), LocalTime.parse(time),
                "Fuite sous l'évier", new AddressInput("12 rue des Orangers", "Maarif", "Casablanca"));
    }
}
