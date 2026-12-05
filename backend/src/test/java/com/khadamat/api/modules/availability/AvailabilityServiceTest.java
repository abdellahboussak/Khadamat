/*
 * Projet : KHADAMAT
 * Fichier : AvailabilityServiceTest.java
 * Description : Tests unitaires de la validation des plages de disponibilite
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.availability;

import com.khadamat.api.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AvailabilityServiceTest {

    private static AvailabilityItem item(int day, String start, String end) {
        return new AvailabilityItem(day, LocalTime.parse(start), LocalTime.parse(end));
    }

    @Test
    void rejectsEndBeforeStart() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> AvailabilityService.validate(List.of(item(1, "12:00", "09:00"))));
        assertEquals("INVALID_TIME_RANGE", ex.getCode());
    }

    @Test
    void rejectsEmptyRange() {
        assertThrows(BusinessException.class,
                () -> AvailabilityService.validate(List.of(item(1, "09:00", "09:00"))));
    }

    @Test
    void rejectsOverlapOnTheSameDay() {
        BusinessException ex = assertThrows(BusinessException.class, () -> AvailabilityService.validate(
                List.of(item(2, "09:00", "12:00"), item(2, "11:00", "15:00"))));
        assertEquals("AVAILABILITY_OVERLAP", ex.getCode());
    }

    @Test
    void acceptsAdjacentRangesAndSameHoursOnDifferentDays() {
        assertDoesNotThrow(() -> AvailabilityService.validate(List.of(
                item(2, "09:00", "12:00"), item(2, "12:00", "15:00"), item(3, "09:00", "12:00"))));
    }

    @Test
    void acceptsEmptyListMeaningNoAvailability() {
        assertDoesNotThrow(() -> AvailabilityService.validate(List.of()));
    }
}
