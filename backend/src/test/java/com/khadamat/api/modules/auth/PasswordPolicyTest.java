/*
 * Projet : KHADAMAT
 * Fichier : PasswordPolicyTest.java
 * Description : Tests unitaires de la politique de mot de passe
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyTest {

    @Test
    void acceptsLettersAndDigitsOfEightCharacters() {
        assertTrue(PasswordPolicy.isValid("Motdepasse1"));
        assertTrue(PasswordPolicy.isValid("abcdefg1"));
    }

    @Test
    void rejectsTooShort() {
        assertFalse(PasswordPolicy.isValid("Abc123"));
    }

    @Test
    void rejectsWithoutDigit() {
        assertFalse(PasswordPolicy.isValid("Motdepasse"));
    }

    @Test
    void rejectsWithoutLetter() {
        assertFalse(PasswordPolicy.isValid("12345678"));
    }

    @Test
    void rejectsNullAndTooLong() {
        assertFalse(PasswordPolicy.isValid(null));
        assertFalse(PasswordPolicy.isValid("a1".repeat(40)));
    }
}
