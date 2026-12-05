/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalRepository.java
 * Description : Acces base de donnees pour les profils professionnels (recherche filtree)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.professional;

import com.khadamat.api.modules.user.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProfessionalRepository extends JpaRepository<Professional, Long> {

    /**
     * Recherche des professionnels verifies et actifs. Aucun parametre n'est nul : les filtres absents
     * sont remplaces par des valeurs neutres ("%", 0, prix maximal) pour garder une requete simple.
     */
    @Query("select p from Professional p where p.verificationStatus = :verified "
            + "and exists (select u.id from User u where u.id = p.userId and u.status = :active) "
            + "and lower(p.city) like :city and p.ratingAvg >= :minRating "
            + "and exists (select s.id from ServiceOffer s where s.professionalId = p.userId and s.active = true "
            + "  and (:categoryId = 0 or s.categoryId = :categoryId) and s.priceMin <= :maxPrice "
            + "  and (lower(s.title) like :q or lower(p.businessName) like :q "
            + "       or lower(coalesce(s.description, '')) like :q))")
    Page<Professional> search(@Param("verified") VerificationStatus verified,
                              @Param("active") UserStatus active,
                              @Param("city") String city,
                              @Param("minRating") BigDecimal minRating,
                              @Param("categoryId") int categoryId,
                              @Param("maxPrice") BigDecimal maxPrice,
                              @Param("q") String q,
                              Pageable pageable);

    /** Verrouille la ligne du professionnel (SELECT ... FOR UPDATE) pour serialiser les acceptations concurrentes. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Professional p where p.userId = :id")
    Optional<Professional> findForUpdate(@Param("id") Long id);

    List<Professional> findByVerificationStatusOrderByUserIdAsc(VerificationStatus status);
}
