/*
 * Projet : KHADAMAT
 * Fichier : TokenUtilTest.java
 * Description : Tests unitaires du hachage et de la generation de jetons
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class TokenUtilTest {

    @Test
    void sha256MatchesKnownVector() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                TokenUtil.sha256Hex("abc"));
    }

    @Test
    void randomTokensAreLongAndDifferent() {
        String a = TokenUtil.newRandomToken();
        String b = TokenUtil.newRandomToken();
        assertEquals(43, a.length());
        assertNotEquals(a, b);
    }
}
