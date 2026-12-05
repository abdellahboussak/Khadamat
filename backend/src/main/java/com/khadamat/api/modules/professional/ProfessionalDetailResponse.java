/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalDetailResponse.java
 * Description : Fiche complete d'un professionnel avec ses services
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.professional;

import com.khadamat.api.modules.catalog.ServiceResponse;

import java.math.BigDecimal;
import java.util.List;

public record ProfessionalDetailResponse(
        Long id,
        String businessName,
        String city,
        String district,
        BigDecimal ratingAvg,
        int ratingCount,
        int completedCount,
        boolean verified,
        VerificationStatus verificationStatus,
        String bio,
        int experienceYears,
        int serviceRadiusKm,
        BigDecimal priceFrom,
        String photoPath,
        Double latitude,
        Double longitude,
        List<ServiceResponse> services) {
}
