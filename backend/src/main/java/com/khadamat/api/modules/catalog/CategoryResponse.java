/*
 * Projet : KHADAMAT
 * Fichier : CategoryResponse.java
 * Description : Representation publique d'une categorie
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

public record CategoryResponse(Integer id, String nameFr, String nameAr, String description, String icon) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getNameFr(), c.getNameAr(), c.getDescription(), c.getIcon());
    }
}
