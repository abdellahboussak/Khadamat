/*
 * Projet : KHADAMAT
 * Fichier : DiagnosticAssistantTest.java
 * Description : Tests unitaires de l'assistant de diagnostic (francais et arabe)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.assistant;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagnosticAssistantTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    @Test
    void theExampleFromTheProjectBrief() {
        DiagnosticAssistant.Result r = DiagnosticAssistant.analyze(
                "Mon robinet fuit et je cherche quelqu'un qui peut venir demain matin.", TODAY);
        assertEquals("Plomberie", r.categoryName());
        assertEquals(TODAY.plusDays(1), r.date());
        assertFalse(r.urgent());
    }

    @Test
    void electricityIsDetectedWithAccentsIgnored() {
        assertEquals("Électricité", DiagnosticAssistant.analyze("Une prise ne marche plus et l'ampoule grille", TODAY).categoryName());
        assertEquals("Électricité", DiagnosticAssistant.analyze("PANNE DE COURANT dans la cuisine", TODAY).categoryName());
    }

    @Test
    void cleaningAndRepair() {
        assertEquals("Ménage", DiagnosticAssistant.analyze("Je cherche un nettoyage complet de mon appartement", TODAY).categoryName());
        assertEquals("Réparation", DiagnosticAssistant.analyze("La serrure de ma porte est cassée", TODAY).categoryName());
        assertEquals("Réparation", DiagnosticAssistant.analyze("Ma machine à laver ne marche plus", TODAY).categoryName());
    }

    @Test
    void arabicKeywords() {
        assertEquals("Plomberie", DiagnosticAssistant.analyze("عندي تسرب في الحنفية", TODAY).categoryName());
        assertEquals("Ménage", DiagnosticAssistant.analyze("أحتاج تنظيف المنزل", TODAY).categoryName());
    }

    @Test
    void urgencyMeansTodayAndIsFlagged() {
        DiagnosticAssistant.Result r = DiagnosticAssistant.analyze("Urgent ! fuite d'eau, ça inonde la salle de bain", TODAY);
        assertEquals("Plomberie", r.categoryName());
        assertTrue(r.urgent());
        assertEquals(TODAY, r.date());
    }

    @Test
    void dayAfterTomorrowIsNotConfusedWithTomorrow() {
        assertEquals(TODAY.plusDays(2), DiagnosticAssistant.analyze("fuite, passez après-demain", TODAY).date());
    }

    @Test
    void unrelatedTextGivesNoCategoryAndNoDate() {
        DiagnosticAssistant.Result r = DiagnosticAssistant.analyze("Bonjour, comment allez-vous ?", TODAY);
        assertNull(r.categoryName());
        assertNull(r.date());
        assertEquals(0, r.matches());
    }

    @Test
    void nullOrEmptyTextIsSafe() {
        assertNull(DiagnosticAssistant.analyze(null, TODAY).categoryName());
        assertNull(DiagnosticAssistant.analyze("   ", TODAY).categoryName());
    }

    @Test
    void theCategoryWithTheMostKeywordsWins() {
        // 1 mot de menage, 3 de plomberie
        assertEquals("Plomberie", DiagnosticAssistant.analyze("nettoyage apres fuite du robinet et du tuyau", TODAY).categoryName());
    }

    @Test
    void englishAndEverydayPhrases() {
        assertEquals("Électricité", DiagnosticAssistant.analyze("I have a problem with the lamp in my room", TODAY).categoryName());
        assertEquals("Électricité", DiagnosticAssistant.analyze("the light does not turn on", TODAY).categoryName());
        assertEquals("Plomberie", DiagnosticAssistant.analyze("my tap is leaking", TODAY).categoryName());
        assertEquals("Ménage", DiagnosticAssistant.analyze("I need someone to clean my house", TODAY).categoryName());
        assertEquals("Réparation", DiagnosticAssistant.analyze("my door lock is broken", TODAY).categoryName());
    }

    @Test
    void frenchEverydayPhrases() {
        assertEquals("Électricité", DiagnosticAssistant.analyze("j'ai un problème avec la lampe de ma chambre", TODAY).categoryName());
        assertEquals("Électricité", DiagnosticAssistant.analyze("il n'y a plus de lumière dans le salon", TODAY).categoryName());
        assertEquals("Plomberie", DiagnosticAssistant.analyze("ça coule sous mon évier", TODAY).categoryName());
    }

    @Test
    void oneLetterTyposAreTolerated() {
        assertEquals("Plomberie", DiagnosticAssistant.analyze("mon robinnet fuit", TODAY).categoryName());
        assertEquals("Électricité", DiagnosticAssistant.analyze("ampoul grillée", TODAY).categoryName());
        assertEquals("Ménage", DiagnosticAssistant.analyze("netoyage de la cuisine", TODAY).categoryName());
    }

    @Test
    void wholeWordKeywordsDoNotMatchInsideOtherWords() {
        // "tap" (robinet en anglais) ne doit pas se declencher sur "tapis"
        assertEquals("Ménage", DiagnosticAssistant.analyze("nettoyer le tapis du salon", TODAY).categoryName());
    }

    @Test
    void genericPhrasesPointToRepairOnlyWhenNothingMoreSpecific() {
        assertEquals("Réparation", DiagnosticAssistant.analyze("ça ne marche plus", TODAY).categoryName());
        assertEquals("Électricité", DiagnosticAssistant.analyze("la prise ne marche plus", TODAY).categoryName());
    }

    @Test
    void arabicWithDefiniteArticleAndDarijaSpelling() {
        assertEquals("Électricité", DiagnosticAssistant.analyze("الضو ما كيخدمش", TODAY).categoryName());
        assertEquals("Électricité", DiagnosticAssistant.analyze("kayn mochkil f lampa", TODAY).categoryName());
    }

    @Test
    void englishDates() {
        assertEquals(TODAY.plusDays(1), DiagnosticAssistant.analyze("my tap is leaking, come tomorrow", TODAY).date());
        assertTrue(DiagnosticAssistant.analyze("my tap is leaking, urgent", TODAY).urgent());
    }

    @Test
    void editDistanceHelper() {
        assertTrue(DiagnosticAssistant.withinOneEdit("robinet", "robinnet"));
        assertTrue(DiagnosticAssistant.withinOneEdit("ampoule", "ampoul"));
        assertTrue(DiagnosticAssistant.withinOneEdit("nettoyage", "netoyage"));
        assertFalse(DiagnosticAssistant.withinOneEdit("robinet", "robot"));
    }
}
