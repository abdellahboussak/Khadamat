/*
 * Projet : KHADAMAT
 * Fichier : PhoneUtil.java
 * Description : Normalisation des numeros de telephone marocains (+212 vers 0)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.user;

public final class PhoneUtil {

    /** Format accepte : 0XXXXXXXXX ou +212XXXXXXXXX (X = 5, 6 ou 7 puis 8 chiffres). */
    public static final String REGEX = "^(\\+212|0)[5-7][0-9]{8}$";

    private PhoneUtil() {
    }

    /** Stocke toujours le numero sous la forme 0XXXXXXXXX. */
    public static String normalize(String raw) {
        String phone = raw.trim();
        if (phone.startsWith("+212")) {
            return "0" + phone.substring(4);
        }
        return phone;
    }
}
