/*
 * Projet : KHADAMAT
 * Fichier : NotificationService.java
 * Description : Creation et consultation des notifications (les push FCM s'ajouteront ici)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.notification;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.common.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    /** Appelee par les autres modules (reservations, avis, verification) dans leur propre transaction. */
    @Transactional
    public void notify(Long userId, String type, String title, String body, Long bookingId) {
        repository.save(new Notification(userId, type, title, body, bookingId));
    }

    /** Comme notify(), mais sans doublon : ne cree rien si une notification de ce type n'est pas encore lue. */
    @Transactional
    public void notifyOnce(Long userId, String type, String title, String body, Long bookingId) {
        if (!repository.existsByUserIdAndBookingIdAndTypeAndSeenFalse(userId, bookingId, type)) {
            repository.save(new Notification(userId, type, title, body, bookingId));
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, boolean unreadOnly, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<Notification> result = unreadOnly
                ? repository.findByUserIdAndSeenFalse(userId, pageable)
                : repository.findByUserId(userId, pageable);
        return PageResponse.from(result, NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repository.countByUserIdAndSeenFalse(userId);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification n = repository.findById(notificationId)
                .filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                        "Notification introuvable."));
        n.setSeen(true);
        repository.save(n);
    }

    @Transactional
    public void markAllRead(Long userId) {
        repository.markAllSeen(userId);
    }
}
