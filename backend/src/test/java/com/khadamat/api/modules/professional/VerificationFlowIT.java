/*
 * Projet : KHADAMAT
 * Fichier : VerificationFlowIT.java
 * Description : Test d'integration : demande de verification (CIN + photos), decision de l'administrateur, visibilite (MySQL requis)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.professional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.khadamat.api.modules.user.Role;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
class VerificationFlowIT {

    private static final String PASSWORD = "Motdepasse1";
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 2};

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private record Account(long id, String token) {
        String bearer() {
            return "Bearer " + token;
        }
    }

    @Test
    void professionalBecomesVisibleOnlyAfterAdminApproval() throws Exception {
        String business = "Verif-" + UUID.randomUUID();
        Account pro = register("PROFESSIONAL", business);
        Account client = register("CLIENT", null);
        Account admin = createAdmin();

        // Un service actif ne suffit pas : pas encore verifie.
        createService(pro);
        mockMvc.perform(get("/api/professionals").param("q", business).header("Authorization", client.bearer()))
                .andExpect(jsonPath("$.totalElements").value(0));

        // CIN invalide puis valide.
        mockMvc.perform(verificationRequest(pro, "12345", "Test Utilisateur", JPEG, JPEG))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CIN"));
        mockMvc.perform(verificationRequest(pro, "ab123456", "Test Utilisateur", JPEG, JPEG))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));
        // Nom invalide ou fichier qui n'est pas une image : refuses (la CIN seule ne suffit plus).
        mockMvc.perform(verificationRequest(pro, "AB123456", "1234", JPEG, JPEG))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CARD_NAME"));
        mockMvc.perform(verificationRequest(pro, "AB123456", "Test Utilisateur", "texte".getBytes(), JPEG))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_IMAGE"));
        // Deuxieme demande pendant l'attente : refusee.
        mockMvc.perform(verificationRequest(pro, "AB123456", "Test Utilisateur", JPEG, JPEG))
                .andExpect(status().isConflict());

        // Seul l'administrateur accede a la file de verification.
        mockMvc.perform(get("/api/admin/verifications").header("Authorization", client.bearer()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/verifications").header("Authorization", pro.bearer()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/verifications")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/verifications").header("Authorization", admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.professionalId == " + pro.id + ")].cin").value(Matchers.hasItem("AB123456")));

        // Refus avec motif obligatoire, puis nouvelle demande, puis approbation.
        mockMvc.perform(patch("/api/admin/verifications/" + pro.id + "/reject").header("Authorization", admin.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/admin/verifications/" + pro.id + "/reject").header("Authorization", admin.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("note", "CIN illisible"))))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/professionals/me").header("Authorization", pro.bearer()))
                .andExpect(jsonPath("$.verificationStatus").value("REJECTED"));
        mockMvc.perform(verificationRequest(pro, "AB123456", "Test Utilisateur", JPEG, JPEG))
                .andExpect(status().isAccepted());
        mockMvc.perform(patch("/api/admin/verifications/" + pro.id + "/approve").header("Authorization", admin.bearer()))
                .andExpect(status().isNoContent());

        // Maintenant visible, et le professionnel a ete notifie.
        mockMvc.perform(get("/api/professionals").param("q", business).header("Authorization", client.bearer()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].verified").value(true));
        mockMvc.perform(get("/api/notifications").header("Authorization", pro.bearer()))
                .andExpect(jsonPath("$.content[0].type").value("VERIFICATION_APPROVED"));
        // Approuver deux fois est refuse.
        mockMvc.perform(patch("/api/admin/verifications/" + pro.id + "/approve").header("Authorization", admin.bearer()))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------ utilitaires

    private MockHttpServletRequestBuilder verificationRequest(Account pro, String cin, String cardName,
                                                              byte[] card, byte[] selfie) {
        return multipart("/api/professionals/me/verification").file(new MockMultipartFile("cardImage", "carte.jpg", "image/jpeg", card))
                .file(new MockMultipartFile("selfie", "selfie.jpg", "image/jpeg", selfie))
                .param("cin", cin).param("cardName", cardName).header("Authorization", pro.bearer());
    }

    private void createService(Account pro) throws Exception {
        String category = mockMvc.perform(get("/api/categories")).andReturn().getResponse().getContentAsString();
        int categoryId = mapper.readTree(category).get(0).get("id").asInt();
        mockMvc.perform(post("/api/services").header("Authorization", pro.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("categoryId", categoryId, "title", "Service test", "priceMin", 100,
                                "durationMinutes", 60))))
                .andExpect(status().isCreated());
    }

    private Account createAdmin() throws Exception {
        String email = "admin-" + UUID.randomUUID() + "@example.com";
        String phone = String.format("06%08d", new Random().nextInt(100_000_000));
        User admin = userRepository.save(new User(Role.ADMIN, "Karim", "Admin", email, phone,
                passwordEncoder.encode(PASSWORD)));
        return new Account(admin.getId(), login(email));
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
        return new Account(mapper.readTree(registered).get("id").asLong(), login(email));
    }

    private String login(String email) throws Exception {
        String content = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(content).get("accessToken").asText();
    }

    private String json(Object value) throws Exception {
        return mapper.writeValueAsString(value);
    }
}
