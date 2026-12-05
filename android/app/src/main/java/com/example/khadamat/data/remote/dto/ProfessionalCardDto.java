/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalCardDto.java
 * Description : Carte resume d'un professionnel (liste de recherche)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote.dto;

public class ProfessionalCardDto {
    public Long id;
    public String businessName;
    public String city;
    public String district;
    public double ratingAvg;
    public int ratingCount;
    public int completedCount;
    public boolean verified;
    public Double priceFrom;
    public String photoPath;
    public Double distanceKm;
    public Double latitude;
    public Double longitude;
    /** GOOD, FAIR ou HIGH : prix compare a la mediane de la categorie ; null si inconnu. */
    public String priceVerdict;
    public Double smartScore;
    public Integer categoryId;
    public Breakdown breakdown;

    /** Detail du score SmartMatch : "Pourquoi ce professionnel ?". */
    public static class Breakdown {
        public double distance;
        public double availability;
        public double rating;
        public double price;
        public double experience;
        public double total;
    }
}
