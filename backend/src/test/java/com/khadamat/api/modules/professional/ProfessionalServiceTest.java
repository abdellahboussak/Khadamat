/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalServiceTest.java
 * Description : Tests unitaires de la construction des filtres de recherche
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.professional;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfessionalServiceTest {

    @Test
    void absentFilterMatchesEverything() {
        assertEquals("%", ProfessionalService.likePattern(null));
        assertEquals("%", ProfessionalService.likePattern("   "));
    }

    @Test
    void patternIsLowercasedAndTrimmed() {
        assertEquals("%plomberie%", ProfessionalService.likePattern("  Plomberie "));
    }

    @Test
    void userWildcardsAreRemoved() {
        assertEquals("%plomberie%", ProfessionalService.likePattern(" Plomb_%erie "));
        assertEquals("%", ProfessionalService.likePattern("%%__"));
    }
}
