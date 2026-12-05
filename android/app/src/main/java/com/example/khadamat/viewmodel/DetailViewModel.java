/*
 * Projet : KHADAMAT
 * Fichier : DetailViewModel.java
 * Description : ViewModel de la fiche professionnel : details, services et creneaux
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.BookingDtos.ReviewDto;
import com.example.khadamat.data.remote.dto.PageDto;
import com.example.khadamat.data.remote.dto.ProfessionalDetailDto;
import com.example.khadamat.data.repository.CatalogRepository;

import java.util.List;

public class DetailViewModel extends ViewModel {

    private final CatalogRepository repository = AppContainer.get().catalog;

    public final MutableLiveData<ProfessionalDetailDto> detail = new MutableLiveData<>();
    public final MutableLiveData<List<String>> slots = new MutableLiveData<>();
    public final MutableLiveData<List<ReviewDto>> reviews = new MutableLiveData<>();
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();

    // Choix de l'utilisateur, conserves pendant une rotation d'ecran
    public int selectedServicePosition = -1;
    public String selectedDate = null;

    public void loadDetail(long professionalId) {
        ProfessionalDetailDto current = detail.getValue();
        if (current != null && current.id != null && current.id == professionalId) {
            return;
        }
        loading.setValue(true);
        repository.detail(professionalId, new ApiResult<ProfessionalDetailDto>() {
            @Override
            public void onSuccess(ProfessionalDetailDto data) {
                loading.setValue(false);
                detail.setValue(data);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    public void loadReviews(long professionalId) {
        if (reviews.getValue() != null) {
            return;
        }
        com.example.khadamat.core.AppContainer.get().bookings.reviews(professionalId, 0, 3,
                new ApiResult<PageDto<ReviewDto>>() {
                    @Override
                    public void onSuccess(PageDto<ReviewDto> data) {
                        reviews.setValue(data == null ? null : data.content);
                    }

                    @Override
                    public void onError(String code) {
                        // les avis sont facultatifs : pas de message d'erreur
                    }
                });
    }

    public void loadSlots(long professionalId, String isoDate, long serviceId) {
        loading.setValue(true);
        repository.slots(professionalId, isoDate, serviceId, new ApiResult<List<String>>() {
            @Override
            public void onSuccess(List<String> data) {
                loading.setValue(false);
                slots.setValue(data);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    public void clearError() {
        error.setValue(null);
    }
}
