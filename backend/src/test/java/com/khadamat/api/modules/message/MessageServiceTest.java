/*
 * Projet : KHADAMAT
 * Fichier : MessageServiceTest.java
 * Description : Tests unitaires de la messagerie (participants, conversation fermee, anti-spam)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.message;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.booking.BookingStatus;
import com.khadamat.api.modules.message.MessageService.MessageResponse;
import com.khadamat.api.modules.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
class MessageServiceTest {

    private static final Long CLIENT = 10L;
    private static final Long PRO = 20L;

    @Mock private MessageRepository messageRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private NotificationService notifications;

    private MessageService service;

    @BeforeEach
    void setUp() {
        service = new MessageService(messageRepository, bookingRepository, notifications);
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            ReflectionTestUtils.setField(m, "id", 1L);
            return m;
        });
    }

    @Test
    void aStrangerCannotReadOrWrite() {
        booking(BookingStatus.ACCEPTED);
        assertEquals("BOOKING_NOT_FOUND", assertThrows(BusinessException.class, () -> service.list(99L, 1L, 0L)).getCode());
        assertEquals("BOOKING_NOT_FOUND", assertThrows(BusinessException.class, () -> service.send(99L, 1L, "salut")).getCode());
        verify(messageRepository, never()).save(any());
    }

    @Test
    void conversationIsClosedForCancelledOrRejectedBookings() {
        for (BookingStatus closed : new BookingStatus[]{BookingStatus.CANCELLED, BookingStatus.REJECTED}) {
            booking(closed);
            assertEquals("CHAT_CLOSED", assertThrows(BusinessException.class, () -> service.send(CLIENT, 1L, "salut")).getCode());
        }
    }

    @Test
    void emptyOrTooLongMessagesAreRefused() {
        booking(BookingStatus.PENDING);
        assertEquals("INVALID_MESSAGE", assertThrows(BusinessException.class, () -> service.send(CLIENT, 1L, "   ")).getCode());
        assertEquals("INVALID_MESSAGE", assertThrows(BusinessException.class, () -> service.send(CLIENT, 1L, "x".repeat(1001))).getCode());
    }

    @Test
    void sendingStoresTheTrimmedMessageAndNotifiesTheOtherPersonOnce() {
        booking(BookingStatus.ACCEPTED);
        MessageResponse r = service.send(CLIENT, 1L, "  Bonjour, je serai là à 10h  ");
        assertEquals("Bonjour, je serai là à 10h", r.body());
        assertTrue(r.mine());
        verify(notifications).notifyOnce(eq(PRO), eq("NEW_MESSAGE"), any(), any(), anyLong());
    }

    @Test
    void listMarksIncomingMessagesAsReadAndFlagsMineCorrectly() {
        booking(BookingStatus.ACCEPTED);
        Message fromPro = new Message(1L, PRO, "Je suis en route");
        ReflectionTestUtils.setField(fromPro, "id", 7L);
        when(messageRepository.findByBookingIdAndIdGreaterThanOrderByIdAsc(eq(1L), eq(0L), any(Pageable.class)))
                .thenReturn(List.of(fromPro));

        List<MessageResponse> messages = service.list(CLIENT, 1L, 0L);

        verify(messageRepository).markRead(eq(1L), eq(CLIENT), any(LocalDateTime.class));
        assertEquals(1, messages.size());
        assertEquals(false, messages.get(0).mine());
    }

    private void booking(BookingStatus status) {
        Booking b = new Booking(CLIENT, PRO, 30L, 40L, LocalDateTime.of(2026, 12, 2, 10, 0), 60, null, BigDecimal.TEN);
        ReflectionTestUtils.setField(b, "id", 1L);
        b.setStatus(status);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(b));
    }
}
