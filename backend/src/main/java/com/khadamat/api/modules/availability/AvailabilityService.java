/*
 * Projet : KHADAMAT
 * Fichier : AvailabilityService.java
 * Description : Regles metier de la semaine type d'un professionnel
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import com.khadamat.api.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AvailabilityService {

    private final AvailabilityRepository availabilityRepository;

    public AvailabilityService(AvailabilityRepository availabilityRepository) {
        this.availabilityRepository = availabilityRepository;
    }

    @Transactional(readOnly = true)
    public List<AvailabilityItem> list(Long professionalId) {
        return availabilityRepository.findByProfessionalIdOrderByDayOfWeekAscStartTimeAsc(professionalId).stream()
                .map(a -> new AvailabilityItem(a.getDayOfWeek(), a.getStartTime(), a.getEndTime()))
                .toList();
    }

    /** Remplace toute la semaine type. Refuse les plages inversees ou qui se chevauchent le meme jour. */
    @Transactional
    public List<AvailabilityItem> replace(Long professionalId, List<AvailabilityItem> items) {
        validate(items);
        availabilityRepository.deleteAllOf(professionalId);
        availabilityRepository.saveAll(items.stream()
                .map(i -> new Availability(professionalId, i.dayOfWeek(), i.startTime(), i.endTime()))
                .toList());
        return list(professionalId);
    }

    static void validate(List<AvailabilityItem> items) {
        for (AvailabilityItem item : items) {
            if (!item.endTime().isAfter(item.startTime())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE",
                        "L'heure de fin doit être après l'heure de début.");
            }
        }
        List<AvailabilityItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingInt(AvailabilityItem::dayOfWeek)
                .thenComparing(AvailabilityItem::startTime));
        for (int i = 1; i < sorted.size(); i++) {
            AvailabilityItem previous = sorted.get(i - 1);
            AvailabilityItem current = sorted.get(i);
            if (previous.dayOfWeek() == current.dayOfWeek()
                    && current.startTime().isBefore(previous.endTime())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "AVAILABILITY_OVERLAP",
                        "Deux plages horaires se chevauchent le même jour.");
            }
        }
    }
}
