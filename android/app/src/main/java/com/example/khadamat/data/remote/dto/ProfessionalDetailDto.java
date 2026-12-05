/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalDetailDto.java
 * Description : Fiche complete d'un professionnel
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote.dto;

import java.util.List;

public class ProfessionalDetailDto {
    public Long id;
    public String businessName;
    public String city;
    public String district;
    public double ratingAvg;
    public int ratingCount;
    public int completedCount;
    public boolean verified;
    public String verificationStatus;
    public String bio;
    public int experienceYears;
    public int serviceRadiusKm;
    public Double priceFrom;
    public String photoPath;
    public Double latitude;
    public Double longitude;
    public List<ServiceDto> services;
}
