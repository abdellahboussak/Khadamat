/*
 * Projet : KHADAMAT
 * Fichier : ServiceRepository.java
 * Description : Acces base de donnees pour les services
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ServiceRepository extends JpaRepository<ServiceOffer, Long> {

    List<ServiceOffer> findByProfessionalIdOrderByIdDesc(Long professionalId);

    List<ServiceOffer> findByProfessionalIdAndActiveTrueOrderByPriceMinAsc(Long professionalId);

    long countByProfessionalId(Long professionalId);

    /** Retourne des lignes {professionalId, prixMinimum} pour plusieurs professionnels en une seule requete. */
    @Query("select s.professionalId, min(s.priceMin) from ServiceOffer s "
            + "where s.active = true and s.professionalId in :ids group by s.professionalId")
    List<Object[]> findMinPrices(@Param("ids") Collection<Long> ids);

    /** Lignes {prix minimum, prix maximum} des services actifs d'une categorie (pour la mediane). */
    @Query("select s.priceMin, s.priceMax from ServiceOffer s where s.categoryId = :categoryId and s.active = true")
    List<Object[]> findPriceRangesByCategory(@Param("categoryId") Integer categoryId);
}
