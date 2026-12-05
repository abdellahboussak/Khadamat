/*
 * Projet : KHADAMAT
 * Fichier : ReviewRepository.java
 * Description : Acces base de donnees pour les evaluations
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBookingId(Long bookingId);

    Page<Review> findByProfessionalId(Long professionalId, Pageable pageable);

    /** Ligne {nombre d'avis, moyenne}. */
    @Query("select count(r), coalesce(avg(r.rating), 0) from Review r where r.professionalId = :professionalId")
    List<Object[]> statsOf(@Param("professionalId") Long professionalId);

    @Query("select r.bookingId from Review r where r.bookingId in :bookingIds")
    List<Long> findReviewedBookingIds(@Param("bookingIds") Collection<Long> bookingIds);
}
