/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalFlowIT.java
 * Description : Test d'integration : professionnel, service, disponibilites, recherche client et creneaux (MySQL requis)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.professional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;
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
class ProfessionalFlowIT {

    private static final String PASSWORD = "Motdepasse1";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private ProfessionalRepository professionalRepository;

    @Test
    void fullCatalogFlow() throws Exception {
        String business = "Plomberie-" + UUID.randomUUID();
        Account pro = register("PROFESSIONAL", business);
        Account client = register("CLIENT", null);

        // Le professionnel cree un service.
        int categoryId = firstCategoryId(client.token);
        String created = mockMvc.perform(post("/api/services").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("categoryId", categoryId, "title", "Réparation de fuite",
                                "priceMin", 150, "priceMax", 300, "durationMinutes", 60))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString();
        long serviceId = mapper.readTree(created).get("id").asLong();

        // Non verifie : invisible pour les clients.
        mockMvc.perform(get("/api/professionals").param("q", business).header("Authorization", client.bearer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/professionals/" + pro.id).header("Authorization", client.bearer()))
                .andExpect(status().isNotFound());

        // L'administrateur verifie le professionnel (simule ici directement en base).
        Professional profile = professionalRepository.findById(pro.id).orElseThrow();
        profile.setVerificationStatus(VerificationStatus.VERIFIED);
        professionalRepository.save(profile);

        // Disponibilites du lundi au samedi.
        List<Map<String, Object>> week = List.of(
                Map.of("dayOfWeek", 1, "startTime", "09:00", "endTime", "12:00"),
                Map.of("dayOfWeek", 2, "startTime", "09:00", "endTime", "12:00"));
        mockMvc.perform(put("/api/professionals/me/availability").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("slots", week))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));

        // Recherche, fiche publique et creneaux.
        mockMvc.perform(get("/api/professionals").param("q", business).param("categoryId", String.valueOf(categoryId))
                        .header("Authorization", client.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].priceFrom").value(150.0))
                .andExpect(jsonPath("$.content[0].verified").value(true));
        mockMvc.perform(get("/api/professionals/" + pro.id).header("Authorization", client.bearer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.services.length()").value(1));

        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        mockMvc.perform(get("/api/professionals/" + pro.id + "/slots").param("date", nextMonday.toString())
                        .param("serviceId", String.valueOf(serviceId)).header("Authorization", client.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("09:00"))
                .andExpect(jsonPath("$.length()").value(5));

        // Un service desactive n'est plus propose.
        mockMvc.perform(patch("/api/services/" + serviceId + "/active").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("active", false))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/professionals").param("q", business).header("Authorization", client.bearer()))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void clientCannotManageServices() throws Exception {
        Account client = register("CLIENT", null);
        mockMvc.perform(post("/api/services").header("Authorization", client.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("categoryId", 1, "title", "X", "priceMin", 10, "durationMinutes", 60))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/services/mine").header("Authorization", client.bearer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void professionalCannotTouchAnotherProfessionalsService() throws Exception {
        Account a = register("PROFESSIONAL", "A-" + UUID.randomUUID());
        Account b = register("PROFESSIONAL", "B-" + UUID.randomUUID());
        int categoryId = firstCategoryId(a.token);
        String created = mockMvc.perform(post("/api/services").header("Authorization", a.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("categoryId", categoryId, "title", "Service A", "priceMin", 100,
                                "durationMinutes", 60))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();

        mockMvc.perform(patch("/api/services/" + id + "/active").header("Authorization", b.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("active", false))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
    }

    @Test
    void invalidPriceRangeIsRejected() throws Exception {
        Account pro = register("PROFESSIONAL", "P-" + UUID.randomUUID());
        int categoryId = firstCategoryId(pro.token);
        mockMvc.perform(post("/api/services").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("categoryId", categoryId, "title", "X", "priceMin", 300,
                                "priceMax", 100, "durationMinutes", 60))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PRICE_RANGE"));
    }

    @Test
    void overlappingAvailabilityIsRejected() throws Exception {
        Account pro = register("PROFESSIONAL", "P-" + UUID.randomUUID());
        List<Map<String, Object>> week = List.of(
                Map.of("dayOfWeek", 1, "startTime", "09:00", "endTime", "12:00"),
                Map.of("dayOfWeek", 1, "startTime", "11:00", "endTime", "14:00"));
        mockMvc.perform(put("/api/professionals/me/availability").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("slots", week))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("AVAILABILITY_OVERLAP"));
    }

    @Test
    void searchRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/professionals")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------ utilitaires

    private record Account(long id, String token) {
        String bearer() {
            return "Bearer " + token;
        }
    }

    private Account register(String role, String businessName) throws Exception {
        String email = "it-" + UUID.randomUUID() + "@example.com";
        String phone = String.format("06%08d", new Random().nextInt(100_000_000));
        Map<String, String> body = new java.util.HashMap<>(Map.of("role", role, "firstName", "Test",
                "lastName", "Utilisateur", "email", email, "phone", phone, "password", PASSWORD, "city", "Rabat"));
        if (businessName != null) {
            body.put("businessName", businessName);
        }
        String registered = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(registered).get("id").asLong();

        String login = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Account(id, mapper.readTree(login).get("accessToken").asText());
    }

    private int firstCategoryId(String token) throws Exception {
        String content = mockMvc.perform(get("/api/categories")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode first = mapper.readTree(content).get(0);
        return first.get("id").asInt();
    }

    private String json(Object value) throws Exception {
        return mapper.writeValueAsString(value);
    }
}
