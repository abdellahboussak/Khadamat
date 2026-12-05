/*
 * Projet : KHADAMAT
 * Fichier : Constants.java
 * Description : Constantes de l'application (adresse du serveur, cles d'Intent)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.core;

public final class Constants {

    /**
     * 10.0.2.2 = l'ordinateur vu depuis l'emulateur Android.
     * Sur un telephone reel : remplacer par l'adresse IP du PC sur le Wi-Fi, ex. "http://192.168.1.20:8080/".
     * La barre finale "/" est obligatoire.
     */
    public static final String BASE_URL = com.example.khadamat.BuildConfig.BASE_URL;

    public static final String EXTRA_PROFESSIONAL_ID = "professionalId";
    public static final String EXTRA_USERNAME = "username";
    public static final String EXTRA_BOOKING_ID = "bookingId";
    public static final String EXTRA_SERVICE_ID = "serviceId";
    public static final String EXTRA_SERVICE_TITLE = "serviceTitle";
    public static final String EXTRA_DATE = "date";
    public static final String EXTRA_TIME = "time";
    public static final String EXTRA_PRICE = "price";
    public static final String EXTRA_CITY = "city";

    private Constants() {
    }
}
