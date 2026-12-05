/*
 * Projet : KHADAMAT
 * Fichier : Format.java
 * Description : Formatage des montants et des dates affiches a l'ecran
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.core;

import java.util.Locale;

public final class Format {

    private Format() {
    }

    /** 150.0 -> "150" ; 149.5 -> "149,50" (selon la langue du telephone). */
    public static String money(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.getDefault(), "%.2f", value);
    }

    /** "2026-12-02" -> "02/12/2026". */
    public static String isoToDisplay(String iso) {
        if (iso == null || iso.length() != 10) {
            return iso;
        }
        return iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
    }

    public static String isoDate(int year, int monthZeroBased, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day);
    }

    /** "2026-12-02T10:00:00" -> "02/12/2026 a 10:00". */
    public static String dateTime(String iso) {
        if (iso == null || iso.length() < 16) {
            return iso == null ? "" : iso;
        }
        return isoToDisplay(iso.substring(0, 10)) + " à " + iso.substring(11, 16);
    }
}
