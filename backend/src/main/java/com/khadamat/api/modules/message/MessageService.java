/*
 * Projet : KHADAMAT
 * Fichier : MessageService.java
 * Description : Messagerie d'une reservation : lecture incrementale (polling) et envoi, reservee aux deux participants
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.message;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.booking.BookingStatus;
import com.khadamat.api.modules.notification.NotificationService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MessageService {

    static final int MAX_BATCH = 100;

    public record MessageResponse(Long id, Long senderId, boolean mine, String body, LocalDateTime sentAt,
                                  boolean read) {
    }

    private final MessageRepository messageRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notifications;

    public MessageService(MessageRepository messageRepository, BookingRepository bookingRepository,
                          NotificationService notifications) {
        this.messageRepository = messageRepository;
        this.bookingRepository = bookingRepository;
        this.notifications = notifications;
    }

    /** Messages dont l'id est superieur a afterId (0 = tout l'historique). Marque comme lus ceux de l'autre personne. */
    @Transactional
    public List<MessageResponse> list(Long userId, Long bookingId, Long afterId) {
        findInvolved(userId, bookingId);
        messageRepository.markRead(bookingId, userId, LocalDateTime.now());
        return messageRepository.findByBookingIdAndIdGreaterThanOrderByIdAsc(bookingId,
                        afterId == null ? 0L : afterId, PageRequest.of(0, MAX_BATCH)).stream()
                .map(m -> toResponse(m, userId)).toList();
    }

    @Transactional
    public MessageResponse send(Long userId, Long bookingId, String body) {
        Booking booking = findInvolved(userId, bookingId);
        if (booking.getStatus() == BookingStatus.REJECTED || booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException(HttpStatus.CONFLICT, "CHAT_CLOSED",
                    "La conversation est fermée : la réservation est annulée ou refusée.");
        }
        String clean = body == null ? "" : body.trim();
        if (clean.isEmpty() || clean.length() > 1000) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_MESSAGE",
                    "Le message doit contenir entre 1 et 1000 caractères.");
        }
        Message saved = messageRepository.save(new Message(bookingId, userId, clean));

        Long other = booking.getClientId().equals(userId) ? booking.getProfessionalId() : booking.getClientId();
        // Une seule notification tant que la precedente n'est pas lue : pas de spam a chaque message.
        notifications.notifyOnce(other, "NEW_MESSAGE", "Nouveau message",
                "Vous avez un nouveau message concernant votre réservation.", bookingId);
        return toResponse(saved, userId);
    }

    /** 404 (et non 403) si la reservation n'est pas la votre. */
    private Booking findInvolved(Long userId, Long bookingId) {
        return bookingRepository.findById(bookingId)
                .filter(b -> b.getClientId().equals(userId) || b.getProfessionalId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Réservation introuvable."));
    }

    private static MessageResponse toResponse(Message m, Long viewerId) {
        return new MessageResponse(m.getId(), m.getSenderId(), m.getSenderId().equals(viewerId), m.getBody(),
                m.getSentAt(), m.getReadAt() != null);
    }
}
