/*
 * Projet : KHADAMAT
 * Fichier : InitialsTest.java
 * Description : Tests unitaires des initiales affichees dans les avatars
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat;

import static org.junit.Assert.assertEquals;

import com.example.khadamat.ui.ProfessionalAdapter;

import org.junit.Test;

public class InitialsTest {

    @Test
    public void twoWordsGiveTwoLetters() {
        assertEquals("PB", ProfessionalAdapter.initials("Plomberie Benali"));
    }

    @Test
    public void oneWordGivesOneLetter() {
        assertEquals("K", ProfessionalAdapter.initials("khadija"));
    }

    @Test
    public void emptyOrNullGiveQuestionMark() {
        assertEquals("?", ProfessionalAdapter.initials(null));
        assertEquals("?", ProfessionalAdapter.initials("   "));
    }
}
