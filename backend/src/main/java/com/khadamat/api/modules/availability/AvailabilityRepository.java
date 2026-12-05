/*
 * Projet : KHADAMAT
 * Fichier : AvailabilityRepository.java
 * Description : Acces base de donnees pour les disponibilites
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    List<Availability> findByProfessionalIdOrderByDayOfWeekAscStartTimeAsc(Long professionalId);

    List<Availability> findByProfessionalIdAndDayOfWeekOrderByStartTimeAsc(Long professionalId, int dayOfWeek);

    long countByProfessionalId(Long professionalId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Availability a where a.professionalId = :professionalId")
    void deleteAllOf(@Param("professionalId") Long professionalId);
}
