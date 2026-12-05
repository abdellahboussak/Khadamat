/*
 * Projet : KHADAMAT
 * Fichier : NotificationResponse.java
 * Description : Representation d'une notification
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.notification;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String type, String title, String body, Long bookingId,
                                   boolean read, LocalDateTime createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getBookingId(),
                n.isSeen(), n.getCreatedAt());
    }
}
