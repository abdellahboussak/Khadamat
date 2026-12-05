/*
 * Projet : KHADAMAT
 * Fichier : CatalogApi.java
 * Description : Interface Retrofit : categories, recherche, fiche professionnel, creneaux
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote;

import com.example.khadamat.data.remote.dto.CategoryDto;
import com.example.khadamat.data.remote.dto.ExtraDtos.AssistantRequest;
import com.example.khadamat.data.remote.dto.ExtraDtos.AssistantResponse;
import com.example.khadamat.data.remote.dto.PageDto;
import com.example.khadamat.data.remote.dto.ProfessionalCardDto;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface CatalogApi {

    @GET("api/categories")
    Call<List<CategoryDto>> categories();

    /** sort : smartmatch (recommandes), rating, distance, price, experience. */
    @GET("api/professionals")
    Call<PageDto<ProfessionalCardDto>> search(@Query("q") String q,
                                              @Query("categoryId") Integer categoryId,
                                              @Query("sort") String sort,
                                              @Query("lat") Double lat,
                                              @Query("lng") Double lng,
                                              @Query("radiusKm") Double radiusKm,
                                              @Query("date") String date,
                                              @Query("page") int page,
                                              @Query("size") int size);

    @POST("api/assistant/analyze")
    Call<AssistantResponse> analyze(@Body AssistantRequest request);

    @GET("api/professionals/{id}")
    Call<ProfessionalDetailDto> detail(@Path("id") long id);

    @GET("api/professionals/{id}/slots")
    Call<List<String>> slots(@Path("id") long id, @Query("date") String date, @Query("serviceId") long serviceId);
}
