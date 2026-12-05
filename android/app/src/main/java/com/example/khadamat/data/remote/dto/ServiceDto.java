/*
 * Projet : KHADAMAT
 * Fichier : ServiceDto.java
 * Description : Service propose par un professionnel
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote.dto;

public class ServiceDto {
    public Long id;
    public Long professionalId;
    public Integer categoryId;
    public String categoryName;
    public String title;
    public String description;
    public double priceMin;
    public Double priceMax;
    public int durationMinutes;
    public boolean active;
}
