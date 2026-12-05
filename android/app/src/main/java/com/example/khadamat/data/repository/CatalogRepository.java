/*
 * Projet : KHADAMAT
 * Fichier : CatalogRepository.java
 * Description : Acces aux categories, a la recherche de professionnels et aux creneaux
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.repository;

import com.example.khadamat.data.remote.ApiCallback;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.CatalogApi;
import com.example.khadamat.data.remote.dto.CategoryDto;
import com.example.khadamat.data.remote.dto.ExtraDtos.AssistantRequest;
import com.example.khadamat.data.remote.dto.ExtraDtos.AssistantResponse;
import com.example.khadamat.data.remote.dto.PageDto;
import com.example.khadamat.data.remote.dto.ProfessionalCardDto;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;

import java.util.List;

public class CatalogRepository {

    private final CatalogApi api;

    public CatalogRepository(CatalogApi api) {
        this.api = api;
    }

    public void categories(ApiResult<List<CategoryDto>> result) {
        api.categories().enqueue(new ApiCallback<List<CategoryDto>>(result));
    }

    public void search(String query, Integer categoryId, String sort, Double lat, Double lng, Double radiusKm,
                       String isoDate, int page, int size, ApiResult<PageDto<ProfessionalCardDto>> result) {
        String q = (query == null || query.isEmpty()) ? null : query;
        api.search(q, categoryId, sort, lat, lng, radiusKm, isoDate, page, size)
                .enqueue(new ApiCallback<PageDto<ProfessionalCardDto>>(result));
    }

    public void analyze(String text, ApiResult<AssistantResponse> result) {
        api.analyze(new AssistantRequest(text)).enqueue(new ApiCallback<AssistantResponse>(result));
    }

    public void detail(long professionalId, ApiResult<ProfessionalDetailDto> result) {
        api.detail(professionalId).enqueue(new ApiCallback<ProfessionalDetailDto>(result));
    }

    public void slots(long professionalId, String isoDate, long serviceId, ApiResult<List<String>> result) {
        api.slots(professionalId, isoDate, serviceId).enqueue(new ApiCallback<List<String>>(result));
    }
}
