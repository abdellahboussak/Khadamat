/*
 * Projet : KHADAMAT
 * Fichier : SlotService.java
 * Description : Calcul des creneaux libres : disponibilites hebdomadaires moins les interventions deja acceptees
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.booking.Booking;
import com.khadamat.api.modules.booking.BookingRepository;
import com.khadamat.api.modules.booking.BookingStatus;
import com.khadamat.api.modules.catalog.ServiceOffer;
import com.khadamat.api.modules.catalog.ServiceRepository;
import com.khadamat.api.modules.professional.ProfessionalService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Genere les heures de debut possibles toutes les 30 minutes dans les plages de disponibilite,
 * en retirant celles qui chevauchent une intervention deja acceptee ou en cours.
 * Les demandes en attente ne bloquent pas : la premiere acceptee prend le creneau.
 */
@Service
public class SlotService {

    static final int STEP_MINUTES = 30;
    static final int MAX_DAYS_AHEAD = 60;
    static final int MIN_NOTICE_HOURS = 1;
    private static final Set<BookingStatus> BLOCKING = EnumSet.of(BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS);

    private final ServiceRepository serviceRepository;
    private final AvailabilityRepository availabilityRepository;
    private final BookingRepository bookingRepository;
    private final ProfessionalService professionalService;
    private final Clock clock;

    public SlotService(ServiceRepository serviceRepository, AvailabilityRepository availabilityRepository,
                       BookingRepository bookingRepository, ProfessionalService professionalService, Clock clock) {
        this.serviceRepository = serviceRepository;
        this.availabilityRepository = availabilityRepository;
        this.bookingRepository = bookingRepository;
        this.professionalService = professionalService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<String> freeSlots(Long professionalId, LocalDate date, Long serviceId) {
        professionalService.requirePublic(professionalId);
        ServiceOffer service = serviceRepository.findById(serviceId)
                .filter(s -> s.getProfessionalId().equals(professionalId) && s.isActive())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND",
                        "Service introuvable."));

        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            return List.of();
        }
        if (date.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "DATE_TOO_FAR",
                    "La réservation n'est possible que dans les " + MAX_DAYS_AHEAD + " prochains jours.");
        }

        int earliestMinute = 0;
        if (date.equals(today)) {
            LocalTime now = LocalTime.now(clock);
            // Si "maintenant + preavis" passe minuit, plus aucun creneau aujourd'hui.
            if (now.plusHours(MIN_NOTICE_HOURS).isBefore(now)) {
                return List.of();
            }
            earliestMinute = now.plusHours(MIN_NOTICE_HOURS).toSecondOfDay() / 60;
        }

        List<Booking> taken = bookingRepository.findOverlapping(professionalId, BLOCKING,
                date.atStartOfDay(), date.plusDays(1).atStartOfDay());

        List<String> slots = new ArrayList<>();
        int duration = service.getDurationMinutes();
        for (Availability window : availabilityRepository
                .findByProfessionalIdAndDayOfWeekOrderByStartTimeAsc(professionalId, date.getDayOfWeek().getValue())) {
            int startMinute = window.getStartTime().toSecondOfDay() / 60;
            int endMinute = window.getEndTime().toSecondOfDay() / 60;
            for (int m = startMinute; m + duration <= endMinute; m += STEP_MINUTES) {
                if (m >= earliestMinute && !overlaps(taken, date, m, duration)) {
                    slots.add(String.format("%02d:%02d", m / 60, m % 60));
                }
            }
        }
        return slots;
    }

    private static boolean overlaps(List<Booking> taken, LocalDate date, int startMinute, int duration) {
        LocalDateTime start = date.atStartOfDay().plusMinutes(startMinute);
        LocalDateTime end = start.plusMinutes(duration);
        for (Booking b : taken) {
            if (b.getScheduledStart().isBefore(end) && b.getScheduledEnd().isAfter(start)) {
                return true;
            }
        }
        return false;
    }
}
