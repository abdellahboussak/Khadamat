/*
 * Projet : KHADAMAT
 * Fichier : BookingCreateViewModel.java
 * Description : ViewModel de l'envoi d'une demande de reservation
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingCreateRequest;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingDto;

public class BookingCreateViewModel extends ViewModel {

    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<BookingDto> created = new MutableLiveData<>();
    public final MutableLiveData<String> error = new MutableLiveData<>();

    public void create(BookingCreateRequest request) {
        if (Boolean.TRUE.equals(loading.getValue())) {
            return; // evite le double envoi
        }
        loading.setValue(true);
        AppContainer.get().bookings.create(request, new ApiResult<BookingDto>() {
            @Override
            public void onSuccess(BookingDto data) {
                loading.setValue(false);
                created.setValue(data);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    public void clearCreated() {
        created.setValue(null);
    }

    public void clearError() {
        error.setValue(null);
    }
}
