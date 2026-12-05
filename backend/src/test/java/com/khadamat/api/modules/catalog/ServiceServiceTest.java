/*
 * Projet : KHADAMAT
 * Fichier : ServiceServiceTest.java
 * Description : Tests unitaires des regles metier des services (categorie, prix, propriete)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import com.khadamat.api.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ServiceServiceTest {

    @Mock
    private ServiceRepository serviceRepository;
    @Mock
    private CategoryRepository categoryRepository;

    private ServiceService service;

    @BeforeEach
    void setUp() {
        service = new ServiceService(serviceRepository, categoryRepository);
        Category plomberie = mock(Category.class);
        when(plomberie.getId()).thenReturn(1);
        when(plomberie.getNameFr()).thenReturn("Plomberie");
        when(plomberie.isActive()).thenReturn(true);
        Category inactive = mock(Category.class);
        when(inactive.isActive()).thenReturn(false);
        when(categoryRepository.findById(1)).thenReturn(Optional.of(plomberie));
        when(categoryRepository.findById(2)).thenReturn(Optional.of(inactive));
        when(categoryRepository.findById(99)).thenReturn(Optional.empty());
        when(categoryRepository.findAll()).thenReturn(List.of(plomberie));
        when(serviceRepository.save(any(ServiceOffer.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createRejectsUnknownCategory() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(7L, request(99, "10", "20")));
        assertEquals("CATEGORY_NOT_FOUND", ex.getCode());
        verify(serviceRepository, never()).save(any());
    }

    @Test
    void createRejectsInactiveCategory() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(7L, request(2, "10", "20")));
        assertEquals("CATEGORY_NOT_FOUND", ex.getCode());
    }

    @Test
    void createRejectsMaxPriceBelowMinPrice() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(7L, request(1, "200", "100")));
        assertEquals("INVALID_PRICE_RANGE", ex.getCode());
    }

    @Test
    void createAcceptsMissingMaxPrice() {
        ServiceResponse response = service.create(7L, request(1, "150", null));
        assertEquals(7L, response.professionalId());
        assertEquals("Plomberie", response.categoryName());
        assertTrue(response.active());
    }

    @Test
    void updateOfAnotherProfessionalsServiceIsNotFound() {
        ServiceOffer others = new ServiceOffer(8L, 1, "Autre", null, BigDecimal.TEN, null, 60);
        when(serviceRepository.findById(10L)).thenReturn(Optional.of(others));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.update(7L, 10L, request(1, "10", "20")));
        assertEquals("SERVICE_NOT_FOUND", ex.getCode());
        verify(serviceRepository, never()).save(any());
    }

    @Test
    void ownerCanDeactivateTheirService() {
        ServiceOffer mine = new ServiceOffer(7L, 1, "Fuite", null, BigDecimal.TEN, null, 60);
        when(serviceRepository.findById(10L)).thenReturn(Optional.of(mine));
        ServiceResponse response = service.setActive(7L, 10L, false);
        assertFalse(response.active());
    }

    private ServiceRequest request(int categoryId, String min, String max) {
        return new ServiceRequest(categoryId, "Réparation de fuite", "Description", new BigDecimal(min),
                max == null ? null : new BigDecimal(max), 60);
    }
}
