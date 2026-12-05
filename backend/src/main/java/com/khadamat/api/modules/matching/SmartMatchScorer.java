/*
 * Projet : KHADAMAT
 * Fichier : SmartMatchScorer.java
 * Description : SmartMatch : score sur 100 explicable (distance, disponibilite, note, prix, experience)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.matching;

import java.math.BigDecimal;

/**
 * Score transparent, sans intelligence artificielle : chaque critere a un poids fixe et le detail est renvoye
 * a l'application pour afficher "Pourquoi ce professionnel ?".
 * <pre>
 * Distance 30 + Disponibilite 20 + Note 25 + Prix 15 + Experience 10 = 100
 * </pre>
 */
public final class SmartMatchScorer {

    public static final double W_DISTANCE = 30;
    public static final double W_AVAILABILITY = 20;
    public static final double W_RATING = 25;
    public static final double W_PRICE = 15;
    public static final double W_EXPERIENCE = 10;

    /** Moyenne bayesienne : un seul avis a 5/5 ne doit pas depasser un professionnel eprouve a 4,6/5. */
    static final double PRIOR_MEAN = 3.5;
    static final double PRIOR_WEIGHT = 5;
    static final int EXPERIENCE_CAP = 20;

    private SmartMatchScorer() {
    }

    public record Breakdown(double distance, double availability, double rating, double price,
                            double experience, double total) {
    }

    /**
     * @param distanceKm        distance client-professionnel, null si inconnue (critere neutre)
     * @param searchRadiusKm    rayon de recherche (au-dela, le score distance est nul)
     * @param availabilityLevel 3 = creneau demande libre, 2 = libre le meme jour, 1 = libre sous 3 jours, 0 = rien
     * @param medianPrice       prix median de la categorie, null si inconnu (critere neutre)
     */
    public static Breakdown score(Double distanceKm, double searchRadiusKm, int availabilityLevel,
                                  double ratingAvg, int ratingCount, BigDecimal price, BigDecimal medianPrice,
                                  int completedCount) {
        double distance = distanceKm == null
                ? W_DISTANCE / 2
                : W_DISTANCE * Math.max(0, 1 - distanceKm / searchRadiusKm);

        double availability;
        switch (availabilityLevel) {
            case 3:
                availability = W_AVAILABILITY;
                break;
            case 2:
                availability = W_AVAILABILITY / 2;
                break;
            case 1:
                availability = W_AVAILABILITY / 4;
                break;
            default:
                availability = 0;
        }

        double bayesian = (ratingCount * ratingAvg + PRIOR_WEIGHT * PRIOR_MEAN) / (ratingCount + PRIOR_WEIGHT);
        double rating = W_RATING * bayesian / 5;

        double priceScore;
        if (price == null || medianPrice == null || medianPrice.signum() <= 0) {
            priceScore = W_PRICE / 2;
        } else {
            double ratio = price.doubleValue() / medianPrice.doubleValue();
            priceScore = W_PRICE * Math.min(1, Math.max(0, 2 - ratio));
        }

        double experience = W_EXPERIENCE * Math.min(1, completedCount / (double) EXPERIENCE_CAP);

        double d = round(distance), a = round(availability), r = round(rating), p = round(priceScore), e = round(experience);
        return new Breakdown(d, a, r, p, e, round(d + a + r + p + e));
    }

    static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
