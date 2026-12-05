/*
 * Projet : KHADAMAT
 * Fichier : MessageRepository.java
 * Description : Acces base de donnees pour les messages
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.message;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByBookingIdAndIdGreaterThanOrderByIdAsc(Long bookingId, Long afterId, Pageable pageable);

    /** Marque comme lus les messages recus (ceux envoyes par l'autre personne). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Message m set m.readAt = :now where m.bookingId = :bookingId and m.senderId <> :readerId "
            + "and m.readAt is null")
    int markRead(@Param("bookingId") Long bookingId, @Param("readerId") Long readerId, @Param("now") LocalDateTime now);
}
