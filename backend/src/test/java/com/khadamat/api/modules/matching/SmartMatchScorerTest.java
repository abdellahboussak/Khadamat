/*
 * Projet : KHADAMAT
 * Fichier : SmartMatchScorerTest.java
 * Description : Tests unitaires du score SmartMatch (exemples verifiables a la main)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.matching;

import com.khadamat.api.modules.matching.SmartMatchScorer.Breakdown;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmartMatchScorerTest {

    private static final double R = 20;
    private static final BigDecimal MEDIAN = new BigDecimal("160");

    @Test
    void professionalAExampleGives89Point38() {
        // 3 km, creneau libre, 4,6 sur 12 avis, 150 MAD, 15 interventions
        Breakdown a = SmartMatchScorer.score(3.0, R, 3, 4.6, 12, new BigDecimal("150"), MEDIAN, 15);
        assertEquals(25.50, a.distance(), 0.001);
        assertEquals(20.00, a.availability(), 0.001);
        assertEquals(21.38, a.rating(), 0.001);   // moyenne bayesienne 4,2765 -> 25 x 4,2765 / 5
        assertEquals(15.00, a.price(), 0.001);
        assertEquals(7.50, a.experience(), 0.001);
        assertEquals(89.38, a.total(), 0.001);
    }

    @Test
    void professionalBExampleGives70Point75() {
        // 1 km, libre le meme jour, 4,9 sur 2 avis, 200 MAD, 3 interventions
        // (le dossier de conception indiquait a tort 72,25 : l'experience vaut 10 x 3 / 20 = 1,5 et non 3)
        Breakdown b = SmartMatchScorer.score(1.0, R, 2, 4.9, 2, new BigDecimal("200"), MEDIAN, 3);
        assertEquals(28.50, b.distance(), 0.001);
        assertEquals(10.00, b.availability(), 0.001);
        assertEquals(19.50, b.rating(), 0.001);
        assertEquals(11.25, b.price(), 0.001);
        assertEquals(1.50, b.experience(), 0.001);
        assertEquals(70.75, b.total(), 0.001);
    }

    @Test
    void aSingleFiveStarReviewDoesNotBeatAnExperiencedProfessional() {
        Breakdown newcomer = SmartMatchScorer.score(5.0, R, 3, 5.0, 1, new BigDecimal("150"), MEDIAN, 1);
        Breakdown veteran = SmartMatchScorer.score(5.0, R, 3, 4.6, 40, new BigDecimal("150"), MEDIAN, 40);
        assertTrue(veteran.total() > newcomer.total());
    }

    @Test
    void noReviewsUsesTheNeutralPrior() {
        Breakdown none = SmartMatchScorer.score(5.0, R, 3, 0, 0, new BigDecimal("150"), MEDIAN, 0);
        assertEquals(17.5, none.rating(), 0.001); // 25 x 3,5 / 5
    }

    @Test
    void beyondTheSearchRadiusTheDistanceScoreIsZero() {
        assertEquals(0.0, SmartMatchScorer.score(35.0, R, 3, 4.0, 5, BigDecimal.TEN, MEDIAN, 5).distance(), 0.001);
    }

    @Test
    void unknownDistanceOrMedianAreNeutralNotPenalised() {
        Breakdown b = SmartMatchScorer.score(null, R, 0, 4.0, 5, null, null, 0);
        assertEquals(15.0, b.distance(), 0.001);
        assertEquals(7.5, b.price(), 0.001);
        assertEquals(0.0, b.availability(), 0.001);
    }

    @Test
    void cheapPriceIsCappedAtTheMaximumAndExpensiveDropsToZero() {
        assertEquals(15.0, SmartMatchScorer.score(1.0, R, 3, 4, 5, new BigDecimal("50"), MEDIAN, 5).price(), 0.001);
        assertEquals(0.0, SmartMatchScorer.score(1.0, R, 3, 4, 5, new BigDecimal("400"), MEDIAN, 5).price(), 0.001);
    }

    @Test
    void totalNeverExceedsOneHundred() {
        Breakdown best = SmartMatchScorer.score(0.0, R, 3, 5.0, 500, new BigDecimal("10"), MEDIAN, 500);
        assertTrue(best.total() <= 100.0);
        assertEquals(30 + 20 + 15 + 10 + (25 * ((500 * 5.0 + 17.5) / 505) / 5), best.total(), 0.02);
    }
}
