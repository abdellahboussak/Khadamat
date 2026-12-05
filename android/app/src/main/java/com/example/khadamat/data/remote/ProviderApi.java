/*
 * Projet : KHADAMAT
 * Fichier : ProviderApi.java
 * Description : Interface Retrofit de l'espace professionnel : mon profil et mes services
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote;

import com.example.khadamat.data.remote.dto.ExtraDtos.ProfileUpdateRequest;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;
import com.example.khadamat.data.remote.dto.ServiceDto;
import com.example.khadamat.data.remote.dto.ServiceRequest;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;

public interface ProviderApi {

    @GET("api/professionals/me")
    Call<ProfessionalDetailDto> me();

    @POST("api/services")
    Call<ServiceDto> createService(@Body ServiceRequest request);

    @PATCH("api/services/{id}/active")
    Call<ServiceDto> setActive(@Path("id") long id, @Body Map<String, Boolean> body);

    /** Envoi multipart : CIN, nom de la carte, photo de la carte et selfie (JPEG). */
    @Multipart
    @POST("api/professionals/me/verification")
    Call<ProfessionalDetailDto> submitVerification(@Part("cin") RequestBody cin, @Part("cardName") RequestBody cardName,
                                                   @Part MultipartBody.Part cardImage, @Part MultipartBody.Part selfie);

    @PUT("api/professionals/me")
    Call<ProfessionalDetailDto> updateProfile(@Body ProfileUpdateRequest request);
}
