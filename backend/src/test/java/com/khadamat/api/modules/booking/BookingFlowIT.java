/*
 * Projet : KHADAMAT
 * Fichier : BookingFlowIT.java
 * Description : Test d'integration : demande, acceptation, conflit de creneau, annulation, avis, notifications (MySQL requis)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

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
class BookingFlowIT {

    private static final String PASSWORD = "Motdepasse1";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private ProfessionalRepository professionalRepository;
    @Autowired private BookingRepository bookingRepository;

    private record Account(long id, String token) {
        String bearer() {
            return "Bearer " + token;
        }
    }

    private record Setup(Account pro, Account clientA, Account clientB, long serviceId, LocalDate date) {
    }

    @Test
    void fullBookingLifecycle() throws Exception {
        Setup s = setup();

        // Deux clients demandent le meme creneau : les demandes en attente ne bloquent pas.
        long bookingA = createBooking(s.clientA, s, "10:00");
        long bookingB = createBooking(s.clientB, s, "10:00");

        // Un client qui n'est pas concerne ne voit pas la reservation (404, pas 403).
        mockMvc.perform(get("/api/bookings/" + bookingA).header("Authorization", s.clientB.bearer()))
                .andExpect(status().isNotFound());

        // Le professionnel voit les deux demandes, sans la rue tant qu'elles ne sont pas acceptees.
        mockMvc.perform(get("/api/bookings/incoming").header("Authorization", s.pro.bearer())
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.content[0].address").value(Matchers.not(Matchers.containsString("rue"))));

        // Acceptation de A : le PIN n'est jamais renvoye au professionnel.
        mockMvc.perform(patch("/api/bookings/" + bookingA + "/accept").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("finalPrice", 180))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.startPin").doesNotExist());

        // Le client A voit son PIN a 4 chiffres.
        mockMvc.perform(get("/api/bookings/" + bookingA).header("Authorization", s.clientA.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startPin").value(Matchers.matchesPattern("[0-9]{4}")))
                .andExpect(jsonPath("$.finalPrice").value(180.0));

        // Accepter B sur le meme creneau est refuse.
        mockMvc.perform(patch("/api/bookings/" + bookingB + "/accept").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("finalPrice", 150))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLOT_UNAVAILABLE"));

        // Le creneau pris disparait de la liste ; ses voisins non chevauchants restent.
        mockMvc.perform(get("/api/professionals/" + s.pro.id + "/slots").header("Authorization", s.clientB.bearer())
                        .param("date", s.date.toString()).param("serviceId", String.valueOf(s.serviceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasItem("09:00")))
                .andExpect(jsonPath("$", Matchers.hasItem("11:00")))
                .andExpect(jsonPath("$", Matchers.not(Matchers.hasItem("10:00"))))
                .andExpect(jsonPath("$", Matchers.not(Matchers.hasItem("09:30"))));

        // Un client ne peut pas accepter, terminer, ni demarrer : roles refuses.
        mockMvc.perform(patch("/api/bookings/" + bookingA + "/complete").header("Authorization", s.clientA.bearer()))
                .andExpect(status().isForbidden());

        // Terminer une reservation seulement acceptee : transition invalide.
        mockMvc.perform(patch("/api/bookings/" + bookingA + "/complete").header("Authorization", s.pro.bearer()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        // Noter avant la fin est refuse.
        mockMvc.perform(post("/api/reviews").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bookingId", bookingA, "rating", 5))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_COMPLETED"));

        // Le client B annule sa demande en attente, sans motif.
        mockMvc.perform(patch("/api/bookings/" + bookingB + "/cancel").header("Authorization", s.clientB.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Annuler une reservation acceptee exige un motif.
        mockMvc.perform(patch("/api/bookings/" + bookingA + "/cancel").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));

        // Notifications : le professionnel a ete prevenu des demandes, le client A de l'acceptation.
        mockMvc.perform(get("/api/notifications/unread-count").header("Authorization", s.pro.bearer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(Matchers.greaterThanOrEqualTo(2)));
        mockMvc.perform(get("/api/notifications").header("Authorization", s.clientA.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("BOOKING_ACCEPTED"));
        mockMvc.perform(patch("/api/notifications/read-all").header("Authorization", s.clientA.bearer()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/notifications/unread-count").header("Authorization", s.clientA.bearer()))
                .andExpect(jsonPath("$.count").value(0));

        // Le demarrage reel exige la date du jour (teste en test unitaire avec horloge fixe) ;
        // ici on force le statut en base pour tester la fin d'intervention puis l'avis.
        Booking booking = bookingRepository.findById(bookingA).orElseThrow();
        booking.setStatus(BookingStatus.IN_PROGRESS);
        bookingRepository.save(booking);

        mockMvc.perform(patch("/api/bookings/" + bookingA + "/complete").header("Authorization", s.pro.bearer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/bookings/" + bookingA).header("Authorization", s.clientA.bearer()))
                .andExpect(jsonPath("$.canReview").value(true))
                .andExpect(jsonPath("$.counterpartPhone").isNotEmpty());

        mockMvc.perform(post("/api/reviews").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bookingId", bookingA, "rating", 5, "comment", "Rapide et propre."))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/reviews").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bookingId", bookingA, "rating", 1))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_ALREADY_EXISTS"));
        mockMvc.perform(post("/api/reviews").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bookingId", bookingA, "rating", 6))))
                .andExpect(status().isBadRequest());

        // La moyenne du professionnel est recalculee et l'avis est public.
        mockMvc.perform(get("/api/professionals/" + s.pro.id).header("Authorization", s.clientB.bearer()))
                .andExpect(jsonPath("$.ratingAvg").value(5.0))
                .andExpect(jsonPath("$.ratingCount").value(1))
                .andExpect(jsonPath("$.completedCount").value(1));
        mockMvc.perform(get("/api/professionals/" + s.pro.id + "/reviews").header("Authorization", s.clientB.bearer()))
                .andExpect(jsonPath("$.content[0].comment").value("Rapide et propre."));
        mockMvc.perform(get("/api/bookings/" + bookingA).header("Authorization", s.clientA.bearer()))
                .andExpect(jsonPath("$.canReview").value(false));
    }

    @Test
    void professionalCancelFreesTheSlotAgain() throws Exception {
        Setup s = setup();
        long id = createBooking(s.clientA, s, "14:00");
        mockMvc.perform(patch("/api/bookings/" + id + "/accept").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("finalPrice", 150))))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/bookings/" + id + "/cancel").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("reason", "Urgence familiale"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledBy").value("PROFESSIONAL"));
        mockMvc.perform(get("/api/professionals/" + s.pro.id + "/slots").header("Authorization", s.clientA.bearer())
                        .param("date", s.date.toString()).param("serviceId", String.valueOf(s.serviceId)))
                .andExpect(jsonPath("$", Matchers.hasItem("14:00")));
        // Une reservation annulee est definitive.
        mockMvc.perform(patch("/api/bookings/" + id + "/accept").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("finalPrice", 150))))
                .andExpect(status().isConflict());
    }

    @Test
    void creationRulesAreEnforcedByTheServer() throws Exception {
        Setup s = setup();
        // Creneau qui n'existe pas (hors disponibilites).
        mockMvc.perform(post("/api/bookings").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(bookingBody(s, "03:00"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SLOT_UNAVAILABLE"));
        // Adresse manquante.
        Map<String, Object> noAddress = bookingBody(s, "10:00");
        noAddress.remove("address");
        mockMvc.perform(post("/api/bookings").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(noAddress)))
                .andExpect(status().isBadRequest());
        // Le professionnel ne peut pas reserver ; sans jeton : 401.
        mockMvc.perform(post("/api/bookings").header("Authorization", s.pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(bookingBody(s, "10:00"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(json(bookingBody(s, "10:00"))))
                .andExpect(status().isUnauthorized());
        // Double clic : la deuxieme demande identique est refusee.
        createBooking(s.clientA, s, "16:00");
        mockMvc.perform(post("/api/bookings").header("Authorization", s.clientA.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(bookingBody(s, "16:00"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BOOKING_ALREADY_EXISTS"));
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
