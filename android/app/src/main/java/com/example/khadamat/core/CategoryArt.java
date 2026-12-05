/*
 * Projet : KHADAMAT
 * Fichier : CategoryArt.java
 * Description : Associe chaque categorie de service a son illustration (plomberie, electricite, menage, reparation)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.core;

import com.example.khadamat.R;

import java.text.Normalizer;
import java.util.Locale;

public final class CategoryArt {

    private CategoryArt() {
    }

    /** Identifiants du script V2 du serveur : 1 plomberie, 2 electricite, 3 menage, 4 reparation. */
    public static int forId(Integer categoryId) {
        if (categoryId == null) {
            return R.drawable.ill_all;
        }
        switch (categoryId) {
            case 1:
                return R.drawable.ill_plumbing;
            case 2:
                return R.drawable.ill_electric;
            case 3:
                return R.drawable.ill_cleaning;
            case 4:
                return R.drawable.ill_repair;
            default:
                return R.drawable.ill_all;
        }
    }

    /** Par le nom francais ou arabe de la categorie ; "illustration generale" si le nom est inconnu. */
    public static int forName(String name) {
        if (name == null) {
            return R.drawable.ill_all;
        }
        String n = Normalizer.normalize(name.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        if (n.contains("plomb") || n.contains("سباك")) {
            return R.drawable.ill_plumbing;
        }
        if (n.contains("electri") || n.contains("كهرب")) {
            return R.drawable.ill_electric;
        }
        if (n.contains("menage") || n.contains("nettoy") || n.contains("تنظيف")) {
            return R.drawable.ill_cleaning;
        }
        if (n.contains("repar") || n.contains("اصلاح") || n.contains("إصلاح")) {
            return R.drawable.ill_repair;
        }
        return R.drawable.ill_all;
    }
}
