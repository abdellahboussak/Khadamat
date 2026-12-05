/*
 * Projet : KHADAMAT
 * Fichier : SmartFeaturesFlowIT.java
 * Description : Test d'integration : SmartMatch, assistant, messagerie et signalements (MySQL requis)
 * Responsable(s) :
 * - EL OUALI Ahmed
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.matching;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.professional.VerificationStatus;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lancer avec : mvn test -Pintegration (base khadamat_test sur MySQL). */
@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmartFeaturesFlowIT {

    private static final String PASSWORD = "Motdepasse1";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private ProfessionalRepository professionalRepository;

    private record Account(long id, String token) {
        String bearer() {
            return "Bearer " + token;
        }
    }

    private record Setup(Account pro, Account clientA, Account clientB, long serviceId, LocalDate date) {
    }

    @Test
    void smartMatchReturnsExplainableScoreAndDistance() throws Exception {
        Setup s = setup();
        // Position du professionnel : Casablanca centre.
        Map<String, Object> profile = new HashMap<>();
        profile.put("businessName", "Pro Smart");
        profile.put("city", "Casablanca");
        profile.put("latitude", 33.5731);
        profile.put("longitude", -7.5898);
        profile.put("serviceRadiusKm", 30);
        mockMvc.perform(put("/api/professionals/me").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(profile)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/professionals").header("Authorization", s.clientA.bearer())
                        .param("sort", "smartmatch").param("lat", "33.58").param("lng", "-7.60")
                        .param("radiusKm", "50").param("q", "Pro Smart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].businessName").value("Pro Smart"))
                .andExpect(jsonPath("$.content[0].distanceKm").value(Matchers.lessThan(5.0)))
                .andExpect(jsonPath("$.content[0].smartScore").value(Matchers.allOf(
                        Matchers.greaterThan(0.0), Matchers.lessThanOrEqualTo(100.0))))
                .andExpect(jsonPath("$.content[0].breakdown.total").exists())
                .andExpect(jsonPath("$.content[0].breakdown.distance").exists());

        // Hors rayon : un point a Marrakech ne retrouve pas ce professionnel dans 5 km.
        mockMvc.perform(get("/api/professionals").header("Authorization", s.clientA.bearer())
                        .param("lat", "31.63").param("lng", "-8.00").param("radiusKm", "5").param("q", "Pro Smart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void assistantSuggestsCategoryAndOnlyForClients() throws Exception {
        Setup s = setup();
        mockMvc.perform(post("/api/assistant/analyze").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("text", "Mon robinet fuit, je cherche quelqu'un demain matin"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").isNotEmpty())
                .andExpect(jsonPath("$.date").value(LocalDate.now().plusDays(1).toString()));
        mockMvc.perform(post("/api/assistant/analyze").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("text", "fuite"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/assistant/analyze").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("text", " "))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void chatIsLimitedToParticipantsAndClosesWithTheBooking() throws Exception {
        Setup s = setup();
        long booking = createBooking(s.clientA, s, "10:00");

        mockMvc.perform(post("/api/bookings/" + booking + "/messages").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("body", "Bonjour, vous venez bien ?"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mine").value(true));
        String list = mockMvc.perform(get("/api/bookings/" + booking + "/messages").header("Authorization", s.pro.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].mine").value(false))
                .andReturn().getResponse().getContentAsString();
        long lastId = mapper.readTree(list).get(0).get("id").asLong();

        // Polling leger : rien de plus recent que le dernier message.
        mockMvc.perform(get("/api/bookings/" + booking + "/messages").header("Authorization", s.pro.bearer())
                        .param("afterId", String.valueOf(lastId)))
                .andExpect(jsonPath("$.length()").value(0));

        // Un tiers n'a aucun acces (404, pas 403) et les messages vides sont refuses.
        mockMvc.perform(get("/api/bookings/" + booking + "/messages").header("Authorization", s.clientB.bearer()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/bookings/" + booking + "/messages").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("body", "  "))))
                .andExpect(status().isBadRequest());

        // Apres annulation, la conversation est fermee.
        mockMvc.perform(patch("/api/bookings/" + booking + "/cancel").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/bookings/" + booking + "/messages").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("body", "Allo ?"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CHAT_CLOSED"));
    }

    @Test
    void reportTargetsTheOtherParticipantAndRejectsOutsiders() throws Exception {
        Setup s = setup();
        long booking = createBooking(s.clientA, s, "11:00");

        mockMvc.perform(post("/api/reports").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bookingId", booking, "kind", "COMPLAINT", "reason", "PRICE_DISPUTE",
                                "details", "Le prix annonce a change."))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"));
        mockMvc.perform(post("/api/reports").header("Authorization", s.clientB.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bookingId", booking, "kind", "REPORT", "reason", "FRAUD"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/reports").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bookingId", booking, "kind", "REPORT", "reason", "N_IMPORTE_QUOI"))))
                .andExpect(status().isBadRequest());
        // La liste d'administration est reservee aux administrateurs.
        mockMvc.perform(get("/api/admin/reports").header("Authorization", s.clientA.bearer()))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ utilitaires

    private Setup setup() throws Exception {
        Account pro = register("PROFESSIONAL", "Pro-" + UUID.randomUUID());
        Account a = register("CLIENT", null);
        Account b = register("CLIENT", null);

        Professional profile = professionalRepository.findById(pro.id).orElseThrow();
        profile.setVerificationStatus(VerificationStatus.VERIFIED);
        professionalRepository.save(profile);

        String category = mockMvc.perform(get("/api/categories")).andReturn().getResponse().getContentAsString();
        int categoryId = mapper.readTree(category).get(0).get("id").asInt();
        String service = mockMvc.perform(post("/api/services").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("categoryId", categoryId, "title", "Réparation de fuite",
                                "priceMin", 150, "durationMinutes", 60))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long serviceId = mapper.readTree(service).get("id").asLong();

        // Ouvert tous les jours de 09:00 a 18:00 : le test marche quelle que soit la date d'execution.
        List<Map<String, Object>> week = new ArrayList<>();
        for (int day = 1; day <= 7; day++) {
            week.add(Map.of("dayOfWeek", day, "startTime", "09:00", "endTime", "18:00"));
        }
        mockMvc.perform(put("/api/professionals/me/availability").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("slots", week))))
                .andExpect(status().isOk());
        return new Setup(pro, a, b, serviceId, LocalDate.now().plusDays(3));
    }

    private Map<String, Object> bookingBody(Setup s, String time) {
        Map<String, Object> body = new HashMap<>();
        body.put("professionalId", s.pro.id);
        body.put("serviceId", s.serviceId);
        body.put("date", s.date.toString());
        body.put("time", time);
        body.put("description", "Fuite sous l'évier");
        body.put("address", Map.of("line1", "12 rue des Orangers", "district", "Maarif", "city", "Casablanca"));
        return body;
    }

    private long createBooking(Account client, Setup s, String time) throws Exception {
        String content = mockMvc.perform(post("/api/bookings").header("Authorization", client.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(bookingBody(s, time))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.startPin").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(content).get("id").asLong();
    }

    private Account register(String role, String businessName) throws Exception {
        String email = "it-" + UUID.randomUUID() + "@example.com";
        String phone = String.format("06%08d", new Random().nextInt(100_000_000));
        Map<String, String> body = new HashMap<>(Map.of("role", role, "firstName", "Test", "lastName", "Utilisateur",
                "email", email, "phone", phone, "password", PASSWORD, "city", "Casablanca"));
        if (businessName != null) {
            body.put("businessName", businessName);
        }
        String registered = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(body))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(registered).get("id").asLong();
        String login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Account(id, mapper.readTree(login).get("accessToken").asText());
    }

    private String json(Object value) throws Exception {
        return mapper.writeValueAsString(value);
    }
}
