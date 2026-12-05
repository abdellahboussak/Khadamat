/*
 * Projet : KHADAMAT
 * Fichier : AssistantController.java
 * Description : Endpoint POST /api/assistant/analyze : propose une categorie et une date a partir d'un texte libre
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.assistant;

import com.khadamat.api.modules.catalog.Category;
import com.khadamat.api.modules.catalog.CategoryRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/assistant")
@PreAuthorize("hasRole('CLIENT')")
public class AssistantController {

    public record AnalyzeRequest(@NotBlank(message = "Décrivez votre problème") @Size(max = 500) String text) {
    }

    public record AnalyzeResponse(Integer categoryId, String categoryName, boolean urgent, String date) {
    }

    private final CategoryRepository categoryRepository;
    private final Clock clock;

    public AssistantController(CategoryRepository categoryRepository, Clock clock) {
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    @PostMapping("/analyze")
    public AnalyzeResponse analyze(@Valid @RequestBody AnalyzeRequest request) {
        DiagnosticAssistant.Result result = DiagnosticAssistant.analyze(request.text(), LocalDate.now(clock));
        Category category = result.categoryName() == null ? null
                : categoryRepository.findByActiveTrueOrderByNameFrAsc().stream()
                .filter(c -> c.getNameFr().equals(result.categoryName())).findFirst().orElse(null);
        return new AnalyzeResponse(category == null ? null : category.getId(),
                category == null ? null : category.getNameFr(), result.urgent(),
                result.date() == null ? null : result.date().toString());
    }
}
