/*
 * Projet : KHADAMAT
 * Fichier : BookingListViewModel.java
 * Description : ViewModel de la liste des reservations (client) ou des demandes recues (professionnel)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingDto;
import com.example.khadamat.data.remote.dto.PageDto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BookingListViewModel extends ViewModel {

    private static final int PAGE_SIZE = 10;

    public final MutableLiveData<List<BookingDto>> items = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<Boolean> hasMore = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();

    public int filterPosition = 0;

    private final List<BookingDto> accumulated = new ArrayList<>();
    private boolean incoming;
    private boolean initialized = false;
    private int nextPage = 0;
    private int generation = 0;

    /** Position 0 = tous ; 1 = en attente ; 2 = acceptees ou en cours ; 3 = terminees ; 4 = annulees ou refusees. */
    static List<String> statusesFor(int position) {
        switch (position) {
            case 1:
                return Arrays.asList("PENDING");
            case 2:
                return Arrays.asList("ACCEPTED", "IN_PROGRESS");
            case 3:
                return Arrays.asList("COMPLETED");
            case 4:
                return Arrays.asList("CANCELLED", "REJECTED");
            default:
                return null;
        }
    }

    public void init(boolean incomingRequests) {
        if (!initialized) {
            initialized = true;
            incoming = incomingRequests;
            reload();
        }
    }

    public void setFilter(int position) {
        if (position != filterPosition) {
            filterPosition = position;
            reload();
        }
    }

    public void reload() {
        generation++;
        nextPage = 0;
        load();
    }

    public void loadMore() {
        if (!Boolean.TRUE.equals(loading.getValue()) && Boolean.TRUE.equals(hasMore.getValue())) {
            load();
        }
    }

    private void load() {
        loading.setValue(true);
        final int requestGeneration = generation;
        final boolean firstPage = nextPage == 0;
        AppContainer.get().bookings.list(incoming, statusesFor(filterPosition), nextPage, PAGE_SIZE,
                new ApiResult<PageDto<BookingDto>>() {
                    @Override
                    public void onSuccess(PageDto<BookingDto> data) {
                        if (requestGeneration != generation) {
                            return;
                        }
                        if (firstPage) {
                            accumulated.clear();
                        }
                        if (data != null && data.content != null) {
                            accumulated.addAll(data.content);
                            hasMore.setValue(data.page + 1 < data.totalPages);
                        }
                        nextPage++;
                        items.setValue(new ArrayList<>(accumulated));
                        loading.setValue(false);
                    }

                    @Override
                    public void onError(String code) {
                        if (requestGeneration != generation) {
                            return;
                        }
                        loading.setValue(false);
                        error.setValue(code);
                    }
                });
    }

    public void clearError() {
        error.setValue(null);
    }
}
