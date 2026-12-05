/*
 * Projet : KHADAMAT
 * Fichier : NotificationsViewModel.java
 * Description : ViewModel de la liste des notifications
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.BookingDtos.NotificationDto;
import com.example.khadamat.data.remote.dto.PageDto;

import java.util.ArrayList;
import java.util.List;

public class NotificationsViewModel extends ViewModel {

    private static final int PAGE_SIZE = 20;

    public final MutableLiveData<List<NotificationDto>> items = new MutableLiveData<>(new ArrayList<>());
    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<Boolean> hasMore = new MutableLiveData<>(false);
    public final MutableLiveData<String> error = new MutableLiveData<>();

    private final List<NotificationDto> accumulated = new ArrayList<>();
    private int nextPage = 0;
    private int generation = 0;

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
        AppContainer.get().notifications.list(nextPage, PAGE_SIZE, new ApiResult<PageDto<NotificationDto>>() {
            @Override
            public void onSuccess(PageDto<NotificationDto> data) {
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

    /** Marque une notification comme lue (affichage immediat, le serveur est prevenu en arriere-plan). */
    public void markRead(NotificationDto notification) {
        if (notification.read) {
            return;
        }
        notification.read = true;
        items.setValue(new ArrayList<>(accumulated));
        AppContainer.get().notifications.markRead(notification.id, new ApiResult<Void>() {
            @Override
            public void onSuccess(Void data) {
            }

            @Override
            public void onError(String code) {
            }
        });
    }

    public void markAllRead() {
        AppContainer.get().notifications.markAllRead(new ApiResult<Void>() {
            @Override
            public void onSuccess(Void data) {
                for (NotificationDto n : accumulated) {
                    n.read = true;
                }
                items.setValue(new ArrayList<>(accumulated));
            }

            @Override
            public void onError(String code) {
                error.setValue(code);
            }
        });
    }

    public void clearError() {
        error.setValue(null);
    }
}
