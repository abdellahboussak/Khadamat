/*
 * Projet : KHADAMAT
 * Fichier : ProviderViewModel.java
 * Description : ViewModel de l'espace professionnel : profil, services, creation, activation
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.CategoryDto;
import com.example.khadamat.data.remote.dto.ExtraDtos.ProfileUpdateRequest;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;
import com.example.khadamat.data.remote.dto.ServiceDto;
import com.example.khadamat.data.remote.dto.ServiceRequest;

import java.util.List;

public class ProviderViewModel extends ViewModel {

    public final MutableLiveData<ProfessionalDetailDto> profile = new MutableLiveData<>();
    public final MutableLiveData<List<CategoryDto>> categories = new MutableLiveData<>();
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<Boolean> saved = new MutableLiveData<>();
    public final MutableLiveData<Boolean> verificationSent = new MutableLiveData<>();
    public final MutableLiveData<Boolean> locationSaved = new MutableLiveData<>();
    public final MutableLiveData<String> error = new MutableLiveData<>();

    public void loadProfile() {
        loading.setValue(true);
        AppContainer.get().provider.me(new ApiResult<ProfessionalDetailDto>() {
            @Override
            public void onSuccess(ProfessionalDetailDto data) {
                loading.setValue(false);
                profile.setValue(data);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    public void loadCategories() {
        if (categories.getValue() != null) {
            return;
        }
        AppContainer.get().catalog.categories(new ApiResult<List<CategoryDto>>() {
            @Override
            public void onSuccess(List<CategoryDto> data) {
                categories.setValue(data);
            }

            @Override
            public void onError(String code) {
                error.setValue(code);
            }
        });
    }

    public void createService(ServiceRequest request) {
        loading.setValue(true);
        AppContainer.get().provider.createService(request, new ApiResult<ServiceDto>() {
            @Override
            public void onSuccess(ServiceDto data) {
                loading.setValue(false);
                saved.setValue(true);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    public void setActive(long serviceId, boolean active) {
        AppContainer.get().provider.setActive(serviceId, active, new ApiResult<ServiceDto>() {
            @Override
            public void onSuccess(ServiceDto data) {
                loadProfile();
            }

            @Override
            public void onError(String code) {
                error.setValue(code);
                loadProfile(); // remet l'interrupteur dans l'etat reel du serveur
            }
        });
    }

    public void submitVerification(String cin, String cardName, byte[] cardImage, byte[] selfie) {
        loading.setValue(true);
        AppContainer.get().provider.submitVerification(cin, cardName, cardImage, selfie, new ApiResult<ProfessionalDetailDto>() {
            @Override
            public void onSuccess(ProfessionalDetailDto data) {
                loading.setValue(false);
                profile.setValue(data);
                verificationSent.setValue(true);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    /** Enregistre la position GPS du professionnel (conserve tous les autres champs de son profil). */
    public void saveLocation(ProfessionalDetailDto current, double lat, double lng) {
        loading.setValue(true);
        AppContainer.get().provider.updateProfile(new ProfileUpdateRequest(current.businessName, current.bio,
                current.experienceYears, current.city, current.district, lat, lng, current.serviceRadiusKm),
                new ApiResult<ProfessionalDetailDto>() {
                    @Override
                    public void onSuccess(ProfessionalDetailDto data) {
                        loading.setValue(false);
                        profile.setValue(data);
                        locationSaved.setValue(true);
                    }

                    @Override
                    public void onError(String code) {
                        loading.setValue(false);
                        error.setValue(code);
                    }
                });
    }

    public void clearLocationSaved() {
        locationSaved.setValue(null);
    }

    public void clearVerificationSent() {
        verificationSent.setValue(null);
    }

    public void clearSaved() {
        saved.setValue(null);
    }

    public void clearError() {
        error.setValue(null);
    }
}
