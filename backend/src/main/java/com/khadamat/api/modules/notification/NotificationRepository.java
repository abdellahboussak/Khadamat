/*
 * Projet : KHADAMAT
 * Fichier : NotificationRepository.java
 * Description : Acces base de donnees pour les notifications
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserId(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndSeenFalse(Long userId, Pageable pageable);

    long countByUserIdAndSeenFalse(Long userId);

    boolean existsByUserIdAndBookingIdAndTypeAndSeenFalse(Long userId, Long bookingId, String type);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Notification n set n.seen = true where n.userId = :userId and n.seen = false")
    int markAllSeen(@Param("userId") Long userId);
}
