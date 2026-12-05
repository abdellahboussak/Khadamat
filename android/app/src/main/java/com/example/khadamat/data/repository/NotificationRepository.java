/*
 * Projet : KHADAMAT
 * Fichier : NotificationRepository.java
 * Description : Acces aux notifications de l'utilisateur
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat.data.repository;

import com.example.khadamat.data.remote.ApiCallback;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.NotificationApi;
import com.example.khadamat.data.remote.dto.BookingDtos.CountDto;
import com.example.khadamat.data.remote.dto.BookingDtos.NotificationDto;
import com.example.khadamat.data.remote.dto.PageDto;

public class NotificationRepository {

    private final NotificationApi api;

    public NotificationRepository(NotificationApi api) {
        this.api = api;
    }

    public void list(int page, int size, ApiResult<PageDto<NotificationDto>> result) {
        api.list(page, size).enqueue(new ApiCallback<PageDto<NotificationDto>>(result));
    }

    public void unreadCount(ApiResult<CountDto> result) {
        api.unreadCount().enqueue(new ApiCallback<CountDto>(result));
    }

    public void markRead(long id, ApiResult<Void> result) {
        api.markRead(id).enqueue(new ApiCallback<Void>(result));
    }

    public void markAllRead(ApiResult<Void> result) {
        api.markAllRead().enqueue(new ApiCallback<Void>(result));
    }
}
