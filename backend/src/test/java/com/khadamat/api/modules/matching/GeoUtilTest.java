/*
 * Projet : KHADAMAT
 * Fichier : GeoUtilTest.java
 * Description : Tests unitaires de la distance GPS
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.matching;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoUtilTest {

    @Test
    void samePointIsZero() {
        assertEquals(0.0, GeoUtil.distanceKm(33.5731, -7.5898, 33.5731, -7.5898), 0.0001);
    }

    @Test
    void casablancaToRabatIsAboutEightySevenKilometres() {
        double d = GeoUtil.distanceKm(33.5731, -7.5898, 34.0209, -6.8416);
        assertTrue(d > 85 && d < 90, "distance obtenue : " + d);
    }

    @Test
    void distanceIsSymmetric() {
        assertEquals(GeoUtil.distanceKm(31.6295, -7.9811, 33.5731, -7.5898),
                GeoUtil.distanceKm(33.5731, -7.5898, 31.6295, -7.9811), 0.0001);
    }
}
