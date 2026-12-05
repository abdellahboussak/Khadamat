/*
 * Projet : KHADAMAT
 * Fichier : ProfessionalController.java
 * Description : Endpoints /api/professionals : recherche, fiche, creneaux, mon profil
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.professional;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.http.MediaType;
import com.khadamat.api.common.PageResponse;
import com.khadamat.api.modules.availability.SlotService;
import com.khadamat.api.modules.matching.SmartMatchService;
import com.khadamat.api.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/professionals")
public class ProfessionalController {

    private final ProfessionalService professionalService;
    private final SlotService slotService;
    private final VerificationService verificationService;
    private final SmartMatchService smartMatchService;

    public ProfessionalController(ProfessionalService professionalService, SlotService slotService,
                                  VerificationService verificationService, SmartMatchService smartMatchService) {
        this.smartMatchService = smartMatchService;
        this.professionalService = professionalService;
        this.slotService = slotService;
        this.verificationService = verificationService;
    }

    /**
     * sort = rating (defaut), experience, price, distance (position requise) ou smartmatch (score sur 100 explicable).
     * lat/lng = position du client ; radiusKm = rayon maximum ; date/time = creneau souhaite (pour SmartMatch).
     */
    @GetMapping
    public PageResponse<ProfessionalCardResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false, defaultValue = "rating") String sort,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime time,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return smartMatchService.search(new SmartMatchService.Query(q, categoryId, city, minRating, maxPrice, sort,
                lat, lng, radiusKm, date, time, page, size));
    }

    // "me" est declare avant "{id}" : Spring choisit toujours la route la plus specifique.
    @GetMapping("/me")
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public ProfessionalDetailResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return professionalService.getMine(principal.id());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public ProfessionalDetailResponse updateMe(@AuthenticationPrincipal UserPrincipal principal,
                                               @Valid @RequestBody UpdateProfessionalRequest request) {
        return professionalService.updateMine(principal.id(), request);
    }

    /** Envoi multipart : cin, cardName (texte) + cardImage, selfie (fichiers JPEG ou PNG). */
    @PostMapping(path = "/me/verification", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public ResponseEntity<ProfessionalDetailResponse> submitVerification(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("cin") String cin, @RequestParam("cardName") String cardName,
            @RequestPart("cardImage") MultipartFile cardImage, @RequestPart("selfie") MultipartFile selfie)
            throws IOException {
        verificationService.submit(principal.id(), cin, cardName, cardImage.getBytes(), selfie.getBytes());
        return ResponseEntity.accepted().body(professionalService.getMine(principal.id()));
    }

    @GetMapping("/{id}")
    public ProfessionalDetailResponse detail(@PathVariable Long id) {
        return professionalService.getPublic(id);
    }

    @GetMapping("/{id}/slots")
    public List<String> slots(@PathVariable Long id,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                              @RequestParam Long serviceId) {
        return slotService.freeSlots(id, date, serviceId);
    }
}
