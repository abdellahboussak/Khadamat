/*
 * Projet : KHADAMAT
 * Fichier : PriceBenchmarkService.java
 * Description : Prix de reference par categorie (mediane) et verdict Prix juste
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.matching;

import com.khadamat.api.modules.catalog.ServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * "Prix juste" : compare un prix a la mediane des services actifs de la meme categorie.
 * GOOD = au moins 10 % sous la mediane, FAIR = dans la zone normale, HIGH = plus de 15 % au-dessus.
 */
@Service
public class PriceBenchmarkService {

    public static final String GOOD = "GOOD";
    public static final String FAIR = "FAIR";
    public static final String HIGH = "HIGH";

    private final ServiceRepository serviceRepository;

    public PriceBenchmarkService(ServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    /** Mediane des prix moyens ((min + max) / 2) de la categorie, null s'il n'y a aucun service. */
    @Transactional(readOnly = true)
    public BigDecimal medianFor(Integer categoryId) {
        List<BigDecimal> mids = new ArrayList<>();
        for (Object[] row : serviceRepository.findPriceRangesByCategory(categoryId)) {
            BigDecimal min = (BigDecimal) row[0];
            BigDecimal max = row[1] == null ? min : (BigDecimal) row[1];
            mids.add(min.add(max).divide(BigDecimal.valueOf(2)));
        }
        return median(mids);
    }

    static BigDecimal median(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return null;
        }
        List<BigDecimal> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2)
                : sorted.get(n / 2 - 1).add(sorted.get(n / 2)).divide(BigDecimal.valueOf(2));
    }

    /** null si aucune reference (moins de deux services dans la categorie : comparaison peu fiable). */
    public static String verdict(BigDecimal price, BigDecimal median) {
        if (price == null || median == null || median.signum() <= 0) {
            return null;
        }
        double ratio = price.doubleValue() / median.doubleValue();
        if (ratio <= 0.90) {
            return GOOD;
        }
        return ratio <= 1.15 ? FAIR : HIGH;
    }
}
