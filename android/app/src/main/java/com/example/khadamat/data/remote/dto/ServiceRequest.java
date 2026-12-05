/*
 * Projet : KHADAMAT
 * Fichier : ServiceRequest.java
 * Description : Corps de creation d'un service
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote.dto;

public class ServiceRequest {
    public final int categoryId;
    public final String title;
    public final String description;
    public final double priceMin;
    public final Double priceMax;
    public final int durationMinutes;

    public ServiceRequest(int categoryId, String title, String description, double priceMin,
                          Double priceMax, int durationMinutes) {
        this.categoryId = categoryId;
        this.title = title;
        this.description = description;
        this.priceMin = priceMin;
        this.priceMax = priceMax;
        this.durationMinutes = durationMinutes;
    }
}
