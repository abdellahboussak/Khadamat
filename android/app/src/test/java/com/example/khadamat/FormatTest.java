/*
 * Projet : KHADAMAT
 * Fichier : FormatTest.java
 * Description : Tests unitaires du formatage des dates et des prix
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

import static org.junit.Assert.assertEquals;

import com.example.khadamat.core.Format;

import org.junit.Test;

import java.util.Locale;

public class FormatTest {

    @Test
    public void moneyWholeNumberHasNoDecimals() {
        assertEquals("150", Format.money(150.0));
    }

    @Test
    public void moneyWithDecimalsUsesTwoDigits() {
        Locale old = Locale.getDefault();
        Locale.setDefault(Locale.FRANCE);
        try {
            assertEquals("149,50", Format.money(149.5));
        } finally {
            Locale.setDefault(old);
        }
    }

    @Test
    public void isoToDisplayReversesTheDate() {
        assertEquals("02/12/2026", Format.isoToDisplay("2026-12-02"));
    }

    @Test
    public void isoToDisplayKeepsInvalidInput() {
        assertEquals("abc", Format.isoToDisplay("abc"));
    }

    @Test
    public void isoDateIsZeroPaddedAndMonthIsZeroBased() {
        assertEquals("2026-01-05", Format.isoDate(2026, 0, 5));
        assertEquals("2026-12-31", Format.isoDate(2026, 11, 31));
    }

    @Test
    public void dateTimeShowsDayAndHour() {
        assertEquals("02/12/2026 à 10:30", Format.dateTime("2026-12-02T10:30:00"));
    }
}
