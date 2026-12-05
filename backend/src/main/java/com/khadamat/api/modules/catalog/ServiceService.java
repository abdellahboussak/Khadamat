/*
 * Projet : KHADAMAT
 * Fichier : ServiceService.java
 * Description : Regles metier des services d'un professionnel (creation, modification, activation)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import com.khadamat.api.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ServiceService {

    private final ServiceRepository serviceRepository;
    private final CategoryRepository categoryRepository;

    public ServiceService(ServiceRepository serviceRepository, CategoryRepository categoryRepository) {
        this.serviceRepository = serviceRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> listMine(Long professionalId) {
        Map<Integer, String> names = categoryNames();
        return serviceRepository.findByProfessionalIdOrderByIdDesc(professionalId).stream()
                .map(s -> ServiceResponse.from(s, names.get(s.getCategoryId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> listActiveOf(Long professionalId) {
        Map<Integer, String> names = categoryNames();
        return serviceRepository.findByProfessionalIdAndActiveTrueOrderByPriceMinAsc(professionalId).stream()
                .map(s -> ServiceResponse.from(s, names.get(s.getCategoryId())))
                .toList();
    }

    @Transactional
    public ServiceResponse create(Long professionalId, ServiceRequest req) {
        checkCategory(req.categoryId());
        checkPrices(req);
        ServiceOffer service = new ServiceOffer(professionalId, req.categoryId(), req.title().trim(),
                blankToNull(req.description()), req.priceMin(), req.priceMax(), req.durationMinutes());
        return toResponse(serviceRepository.save(service));
    }

    @Transactional
    public ServiceResponse update(Long professionalId, Long serviceId, ServiceRequest req) {
        ServiceOffer service = findOwned(professionalId, serviceId);
        checkCategory(req.categoryId());
        checkPrices(req);
        service.setCategoryId(req.categoryId());
        service.setTitle(req.title().trim());
        service.setDescription(blankToNull(req.description()));
        service.setPriceMin(req.priceMin());
        service.setPriceMax(req.priceMax());
        service.setDurationMinutes(req.durationMinutes());
        return toResponse(serviceRepository.save(service));
    }

    @Transactional
    public ServiceResponse setActive(Long professionalId, Long serviceId, boolean active) {
        ServiceOffer service = findOwned(professionalId, serviceId);
        service.setActive(active);
        return toResponse(serviceRepository.save(service));
    }

    /** 404 (et non 403) si le service appartient a un autre professionnel : on ne revele pas son existence. */
    ServiceOffer findOwned(Long professionalId, Long serviceId) {
        return serviceRepository.findById(serviceId)
                .filter(s -> s.getProfessionalId().equals(professionalId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND",
                        "Service introuvable."));
    }

    private void checkCategory(Integer categoryId) {
        boolean ok = categoryRepository.findById(categoryId).filter(Category::isActive).isPresent();
        if (!ok) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CATEGORY_NOT_FOUND",
                    "Cette catégorie n'existe pas ou n'est plus active.");
        }
    }

    private void checkPrices(ServiceRequest req) {
        if (req.priceMax() != null && req.priceMax().compareTo(req.priceMin()) < 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PRICE_RANGE",
                    "Le prix maximum doit être supérieur ou égal au prix minimum.");
        }
    }

    private ServiceResponse toResponse(ServiceOffer s) {
        return ServiceResponse.from(s, categoryNames().get(s.getCategoryId()));
    }

    private Map<Integer, String> categoryNames() {
        Map<Integer, String> names = new HashMap<>();
        categoryRepository.findAll().forEach(c -> names.put(c.getId(), c.getNameFr()));
        return names;
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
