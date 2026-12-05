/*
 * Projet : KHADAMAT
 * Fichier : PhoneUtilTest.java
 * Description : Tests unitaires de la normalisation des telephones
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth;

import com.khadamat.api.modules.user.PhoneUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhoneUtilTest {

    @Test
    void convertsInternationalFormat() {
        assertEquals("0661234567", PhoneUtil.normalize("+212661234567"));
        assertEquals("0661234567", PhoneUtil.normalize(" 0661234567 "));
    }

    @Test
    void regexAcceptsMoroccanNumbersOnly() {
        assertTrue("0661234567".matches(PhoneUtil.REGEX));
        assertTrue("+212761234567".matches(PhoneUtil.REGEX));
        assertFalse("0161234567".matches(PhoneUtil.REGEX));
        assertFalse("066123456".matches(PhoneUtil.REGEX));
        assertFalse("06612345678".matches(PhoneUtil.REGEX));
    }
}
