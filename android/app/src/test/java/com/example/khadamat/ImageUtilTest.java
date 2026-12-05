/*
 * Projet : KHADAMAT
 * Fichier : ImageUtilTest.java
 * Description : Tests unitaires du calcul de reduction des photos envoyees pour la verification
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import static org.junit.Assert.assertEquals;

import com.example.khadamat.core.ImageUtil;

import org.junit.Test;

public class ImageUtilTest {

    @Test
    public void smallImagesAreNotReduced() {
        assertEquals(1, ImageUtil.sampleSize(800, 1280));
        assertEquals(1, ImageUtil.sampleSize(1280, 1280));
        assertEquals(1, ImageUtil.sampleSize(2000, 1280));
    }

    @Test
    public void bigPhonePhotosAreReducedByPowersOfTwoKeepingEnoughPixels() {
        assertEquals(2, ImageUtil.sampleSize(4000, 1280));   // 4000 -> 2000 (>= 1280)
        assertEquals(4, ImageUtil.sampleSize(5200, 1280));   // 5200 -> 1300
        assertEquals(1, ImageUtil.sampleSize(2559, 1280));   // la moitie (1279) serait trop petite
    }
}
