/*
 * Projet : KHADAMAT
 * Fichier : PriceBenchmarkServiceTest.java
 * Description : Tests unitaires de la mediane et du verdict Prix juste
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.matching;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PriceBenchmarkServiceTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Test
    void medianOfAnOddAndAnEvenList() {
        assertEquals(0, bd("150").compareTo(PriceBenchmarkService.median(List.of(bd("100"), bd("300"), bd("150")))));
        assertEquals(0, bd("175").compareTo(PriceBenchmarkService.median(List.of(bd("100"), bd("150"), bd("200"), bd("400")))));
        assertNull(PriceBenchmarkService.median(List.of()));
    }

    @Test
    void verdictThresholds() {
        BigDecimal median = bd("200");
        assertEquals("GOOD", PriceBenchmarkService.verdict(bd("180"), median));   // exactement -10 %
        assertEquals("FAIR", PriceBenchmarkService.verdict(bd("181"), median));
        assertEquals("FAIR", PriceBenchmarkService.verdict(bd("230"), median));   // exactement +15 %
        assertEquals("HIGH", PriceBenchmarkService.verdict(bd("231"), median));
    }

    @Test
    void noReferenceMeansNoVerdict() {
        assertNull(PriceBenchmarkService.verdict(bd("100"), null));
        assertNull(PriceBenchmarkService.verdict(null, bd("100")));
        assertNull(PriceBenchmarkService.verdict(bd("100"), BigDecimal.ZERO));
    }
}
