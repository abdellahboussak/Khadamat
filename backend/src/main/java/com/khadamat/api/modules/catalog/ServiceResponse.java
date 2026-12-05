/*
 * Projet : KHADAMAT
 * Fichier : ServiceResponse.java
 * Description : Representation d'un service
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import java.math.BigDecimal;

public record ServiceResponse(
        Long id,
        Long professionalId,
        Integer categoryId,
        String categoryName,
        String title,
        String description,
        BigDecimal priceMin,
        BigDecimal priceMax,
        int durationMinutes,
        boolean active) {

    public static ServiceResponse from(ServiceOffer s, String categoryName) {
        return new ServiceResponse(s.getId(), s.getProfessionalId(), s.getCategoryId(), categoryName,
                s.getTitle(), s.getDescription(), s.getPriceMin(), s.getPriceMax(),
                s.getDurationMinutes(), s.isActive());
    }
}
