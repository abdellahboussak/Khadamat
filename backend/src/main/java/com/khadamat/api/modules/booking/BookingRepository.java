/*
 * Projet : KHADAMAT
 * Fichier : BookingRepository.java
 * Description : Acces base de donnees pour les reservations (listes, chevauchements, expiration)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Page<Booking> findByClientIdAndStatusIn(Long clientId, Collection<BookingStatus> statuses, Pageable pageable);

    Page<Booking> findByProfessionalIdAndStatusIn(Long professionalId, Collection<BookingStatus> statuses,
                                                   Pageable pageable);

    /** Reservations du professionnel qui bloquent l'intervalle [start, end[ (statuts passes en parametre). */
    @Query("select b from Booking b where b.professionalId = :professionalId and b.status in :statuses "
            + "and b.scheduledStart < :end and b.scheduledEnd > :start")
    List<Booking> findOverlapping(@Param("professionalId") Long professionalId,
                                  @Param("statuses") Collection<BookingStatus> statuses,
                                  @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    boolean existsByClientIdAndProfessionalIdAndScheduledStartAndStatus(Long clientId, Long professionalId,
                                                                        LocalDateTime start, BookingStatus status);

    List<Booking> findByStatusAndCreatedAtBefore(BookingStatus status, LocalDateTime before);

    List<Booking> findByStatusAndScheduledStartBefore(BookingStatus status, LocalDateTime before);
}
