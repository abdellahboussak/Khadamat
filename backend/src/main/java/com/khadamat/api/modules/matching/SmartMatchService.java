/*
 * Projet : KHADAMAT
 * Fichier : SmartMatchService.java
 * Description : Recherche de professionnels : filtres, distance, SmartMatch explicable, verdict Prix juste, tri, pagination
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.matching;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.common.PageResponse;
import com.khadamat.api.modules.availability.SlotService;
import com.khadamat.api.modules.catalog.ServiceOffer;
import com.khadamat.api.modules.catalog.ServiceRepository;
import com.khadamat.api.modules.matching.SmartMatchScorer.Breakdown;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalCardResponse;
import com.khadamat.api.modules.professional.ProfessionalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SmartMatchService {

    static final double DEFAULT_RADIUS_KM = 20;

    /** Parametres de recherche. lat/lng = position du client (facultative) ; date/time = creneau souhaite. */
    public record Query(String q, Integer categoryId, String city, Double minRating, Double maxPrice, String sort,
                        Double lat, Double lng, Double radiusKm, LocalDate date, LocalTime time,
                        int page, int size) {
    }

    private final ProfessionalService professionalService;
    private final ServiceRepository serviceRepository;
    private final PriceBenchmarkService benchmark;
    private final SlotService slotService;
    private final Clock clock;

    public SmartMatchService(ProfessionalService professionalService, ServiceRepository serviceRepository,
                             PriceBenchmarkService benchmark, SlotService slotService, Clock clock) {
        this.professionalService = professionalService;
        this.serviceRepository = serviceRepository;
        this.benchmark = benchmark;
        this.slotService = slotService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProfessionalCardResponse> search(Query query) {
        boolean hasPosition = query.lat() != null && query.lng() != null;
        double radius = query.radiusKm() == null || query.radiusKm() <= 0 ? DEFAULT_RADIUS_KM : query.radiusKm();
        String sort = query.sort() == null ? "rating" : query.sort();
        if (("distance".equals(sort)) && !hasPosition) {
            sort = "rating"; // sans position, le tri par distance n'a pas de sens
        }

        Map<Integer, BigDecimal> medians = new HashMap<>();
        List<ProfessionalCardResponse> cards = new ArrayList<>();
        for (Professional p : professionalService.candidates(query.q(), query.categoryId(), query.city(),
                query.minRating(), query.maxPrice())) {
            Double distance = hasPosition && p.getLatitude() != null && p.getLongitude() != null
                    ? GeoUtil.distanceKm(query.lat(), query.lng(), p.getLatitude().doubleValue(),
                    p.getLongitude().doubleValue())
                    : null;
            // Un professionnel dont on connait la position et qui est hors du rayon demande est ecarte.
            if (query.radiusKm() != null && distance != null && distance > radius) {
                continue;
            }
            List<ServiceOffer> services = serviceRepository
                    .findByProfessionalIdAndActiveTrueOrderByPriceMinAsc(p.getUserId());
            ServiceOffer cheapest = services.isEmpty() ? null : services.get(0);
            BigDecimal price = cheapest == null ? null : cheapest.getPriceMin();
            BigDecimal median = cheapest == null ? null
                    : medians.computeIfAbsent(cheapest.getCategoryId(), benchmark::medianFor);

            Breakdown breakdown = null;
            if ("smartmatch".equals(sort)) {
                int level = cheapest == null ? 0 : availabilityLevel(p.getUserId(), cheapest, query);
                breakdown = SmartMatchScorer.score(distance, radius, level, p.getRatingAvg().doubleValue(),
                        p.getRatingCount(), price, median, p.getCompletedCount());
            }
            cards.add(new ProfessionalCardResponse(p.getUserId(), p.getBusinessName(), p.getCity(), p.getDistrict(),
                    p.getRatingAvg(), p.getRatingCount(), p.getCompletedCount(), true, price, p.getPhotoPath(),
                    distance == null ? null : Math.round(distance * 10) / 10.0,
                    p.getLatitude() == null ? null : p.getLatitude().doubleValue(),
                    p.getLongitude() == null ? null : p.getLongitude().doubleValue(),
                    PriceBenchmarkService.verdict(price, median),
                    breakdown == null ? null : breakdown.total(), breakdown,
                    cheapest == null ? null : cheapest.getCategoryId()));
        }

        cards.sort(comparator(sort));
        int size = Math.min(Math.max(query.size(), 1), 50);
        int page = Math.max(query.page(), 0);
        int from = Math.min(page * size, cards.size());
        int to = Math.min(from + size, cards.size());
        int totalPages = (int) Math.ceil(cards.size() / (double) size);
        return new PageResponse<>(cards.subList(from, to), page, size, cards.size(), totalPages);
    }

    /** 3 = creneau demande libre ; 2 = autre creneau libre ce jour-la ; 1 = libre dans les 3 jours suivants ; 0 = rien. */
    private int availabilityLevel(Long professionalId, ServiceOffer service, Query query) {
        LocalDate day = query.date() != null ? query.date() : LocalDate.now(clock).plusDays(1);
        List<String> slots = safeSlots(professionalId, day, service.getId());
        if (!slots.isEmpty()) {
            if (query.time() == null) {
                return 3;
            }
            String wanted = String.format("%02d:%02d", query.time().getHour(), query.time().getMinute());
            return slots.contains(wanted) ? 3 : 2;
        }
        for (int i = 1; i <= 3; i++) {
            if (!safeSlots(professionalId, day.plusDays(i), service.getId()).isEmpty()) {
                return 1;
            }
        }
        return 0;
    }

    private List<String> safeSlots(Long professionalId, LocalDate day, Long serviceId) {
        try {
            return slotService.freeSlots(professionalId, day, serviceId);
        } catch (BusinessException e) {
            return List.of(); // date trop lointaine, service desactive... : pas de creneau
        }
    }

    private static Comparator<ProfessionalCardResponse> comparator(String sort) {
        Comparator<ProfessionalCardResponse> byId = Comparator.comparing(ProfessionalCardResponse::id);
        switch (sort) {
            case "smartmatch":
                return Comparator.comparing(ProfessionalCardResponse::smartScore, Comparator.reverseOrder()).thenComparing(byId);
            case "distance":
                return Comparator.comparing(ProfessionalCardResponse::distanceKm,
                        Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(byId);
            case "price":
                return Comparator.comparing(ProfessionalCardResponse::priceFrom,
                        Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(byId);
            case "experience":
                return Comparator.comparingInt(ProfessionalCardResponse::completedCount).reversed()
                        .thenComparing(ProfessionalCardResponse::ratingAvg, Comparator.reverseOrder()).thenComparing(byId);
            default:
                return Comparator.comparing(ProfessionalCardResponse::ratingAvg, Comparator.reverseOrder())
                        .thenComparing(Comparator.comparingInt(ProfessionalCardResponse::completedCount).reversed())
                        .thenComparing(byId);
        }
    }
}
