/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalCardResponse.java
 * Description : Carte resume d'un professionnel (liste, carte, SmartMatch)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.professional;

import com.khadamat.api.modules.matching.SmartMatchScorer.Breakdown;

import java.math.BigDecimal;

public record ProfessionalCardResponse(
        Long id,
        String businessName,
        String city,
        String district,
        BigDecimal ratingAvg,
        int ratingCount,
        int completedCount,
        boolean verified,
        BigDecimal priceFrom,
        String photoPath,
        Double distanceKm,
        Double latitude,
        Double longitude,
        String priceVerdict,
        Double smartScore,
        Breakdown breakdown,
        Integer categoryId) {
}
