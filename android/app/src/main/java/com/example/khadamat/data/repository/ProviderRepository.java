/*
 * Projet : KHADAMAT
 * Fichier : ProviderRepository.java
 * Description : Acces a l'espace professionnel : mon profil et mes services
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.repository;

import com.example.khadamat.data.remote.ApiCallback;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.ProviderApi;
import com.example.khadamat.data.remote.dto.ExtraDtos.ProfileUpdateRequest;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;
import com.example.khadamat.data.remote.dto.ServiceDto;
import com.example.khadamat.data.remote.dto.ServiceRequest;

import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

public class ProviderRepository {

    private final ProviderApi api;

    public ProviderRepository(ProviderApi api) {
        this.api = api;
    }

    public void me(ApiResult<ProfessionalDetailDto> result) {
        api.me().enqueue(new ApiCallback<ProfessionalDetailDto>(result));
    }

    public void createService(ServiceRequest request, ApiResult<ServiceDto> result) {
        api.createService(request).enqueue(new ApiCallback<ServiceDto>(result));
    }

    public void setActive(long serviceId, boolean active, ApiResult<ServiceDto> result) {
        Map<String, Boolean> body = new HashMap<>();
        body.put("active", active);
        api.setActive(serviceId, body).enqueue(new ApiCallback<ServiceDto>(result));
    }

    public void submitVerification(String cin, String cardName, byte[] cardImage, byte[] selfie,
                                   ApiResult<ProfessionalDetailDto> result) {
        MediaType text = MediaType.parse("text/plain; charset=utf-8");
        MediaType jpeg = MediaType.parse("image/jpeg");
        api.submitVerification(RequestBody.create(cin, text), RequestBody.create(cardName, text),
                MultipartBody.Part.createFormData("cardImage", "carte.jpg", RequestBody.create(cardImage, jpeg)),
                MultipartBody.Part.createFormData("selfie", "selfie.jpg", RequestBody.create(selfie, jpeg)))
                .enqueue(new ApiCallback<ProfessionalDetailDto>(result));
    }

    public void updateProfile(ProfileUpdateRequest request, ApiResult<ProfessionalDetailDto> result) {
        api.updateProfile(request).enqueue(new ApiCallback<ProfessionalDetailDto>(result));
    }
}
