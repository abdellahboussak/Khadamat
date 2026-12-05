/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalService.java
 * Description : Regles metier des profils professionnels : recherche, fiche publique, mise a jour
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.professional;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.catalog.ServiceResponse;
import com.khadamat.api.modules.catalog.ServiceRepository;
import com.khadamat.api.modules.catalog.ServiceService;
import com.khadamat.api.modules.user.UserRepository;
import com.khadamat.api.modules.user.UserStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class ProfessionalService {

    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000");

    private final ProfessionalRepository professionalRepository;
    private final UserRepository userRepository;
    private final ServiceRepository serviceRepository;
    private final ServiceService serviceService;

    public ProfessionalService(ProfessionalRepository professionalRepository, UserRepository userRepository,
                               ServiceRepository serviceRepository, ServiceService serviceService) {
        this.professionalRepository = professionalRepository;
        this.userRepository = userRepository;
        this.serviceRepository = serviceRepository;
        this.serviceService = serviceService;
    }

    /** Professionnels verifies et actifs, avec au moins un service actif, correspondant aux filtres (sans pagination). */
    @Transactional(readOnly = true)
    public List<Professional> candidates(String q, Integer categoryId, String city, Double minRating, Double maxPrice) {
        BigDecimal min = minRating == null ? BigDecimal.ZERO
                : BigDecimal.valueOf(Math.min(Math.max(minRating, 0), 5));
        BigDecimal max = maxPrice == null ? MAX_PRICE : BigDecimal.valueOf(maxPrice);
        return professionalRepository.search(VerificationStatus.VERIFIED, UserStatus.ACTIVE, likePattern(city), min,
                categoryId == null ? 0 : categoryId, max, likePattern(q), Pageable.unpaged()).getContent();
    }

    @Transactional(readOnly = true)
    public ProfessionalDetailResponse getPublic(Long professionalId) {
        Professional p = requirePublic(professionalId);
        return detail(p, serviceService.listActiveOf(professionalId));
    }

    @Transactional(readOnly = true)
    public ProfessionalDetailResponse getMine(Long professionalId) {
        Professional p = find(professionalId);
        return detail(p, serviceService.listMine(professionalId));
    }

    @Transactional
    public ProfessionalDetailResponse updateMine(Long professionalId, UpdateProfessionalRequest req) {
        Professional p = find(professionalId);
        p.setBusinessName(req.businessName().trim());
        p.setBio(req.bio() == null || req.bio().isBlank() ? null : req.bio().trim());
        if (req.experienceYears() != null) {
            p.setExperienceYears(req.experienceYears());
        }
        p.setCity(req.city().trim());
        p.setDistrict(req.district() == null || req.district().isBlank() ? null : req.district().trim());
        p.setLatitude(req.latitude());
        p.setLongitude(req.longitude());
        if (req.serviceRadiusKm() != null) {
            p.setServiceRadiusKm(req.serviceRadiusKm());
        }
        professionalRepository.save(p);
        return detail(p, serviceService.listMine(professionalId));
    }

    /** Fiche visible par les clients : professionnel verifie et compte actif, sinon 404. */
    @Transactional(readOnly = true)
    public Professional requirePublic(Long professionalId) {
        Professional p = professionalRepository.findById(professionalId)
                .filter(x -> x.getVerificationStatus() == VerificationStatus.VERIFIED)
                .orElseThrow(this::notFound);
        boolean active = userRepository.findById(professionalId)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE).isPresent();
        if (!active) {
            throw notFound();
        }
        return p;
    }

    private Professional find(Long professionalId) {
        return professionalRepository.findById(professionalId).orElseThrow(this::notFound);
    }

    private ProfessionalDetailResponse detail(Professional p, List<ServiceResponse> services) {
        BigDecimal priceFrom = services.stream().filter(ServiceResponse::active)
                .map(ServiceResponse::priceMin).min(BigDecimal::compareTo).orElse(null);
        return new ProfessionalDetailResponse(p.getUserId(), p.getBusinessName(), p.getCity(), p.getDistrict(),
                p.getRatingAvg(), p.getRatingCount(), p.getCompletedCount(),
                p.getVerificationStatus() == VerificationStatus.VERIFIED, p.getVerificationStatus(),
                p.getBio(), p.getExperienceYears(), p.getServiceRadiusKm(), priceFrom, p.getPhotoPath(),
                p.getLatitude() == null ? null : p.getLatitude().doubleValue(),
                p.getLongitude() == null ? null : p.getLongitude().doubleValue(), services);
    }

    /** "%mot%" en minuscules, sans caracteres joker saisis par l'utilisateur ; "%" si le filtre est absent. */
    static String likePattern(String value) {
        if (value == null || value.isBlank()) {
            return "%";
        }
        String clean = value.trim().toLowerCase(Locale.ROOT).replace("%", "").replace("_", "");
        return clean.isEmpty() ? "%" : "%" + clean + "%";
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "PROFESSIONAL_NOT_FOUND", "Professionnel introuvable.");
    }
}
