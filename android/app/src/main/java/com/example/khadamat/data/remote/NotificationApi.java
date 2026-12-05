/*
 * Projet : KHADAMAT
 * Fichier : NotificationApi.java
 * Description : Interface Retrofit : notifications
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.example.khadamat.data.remote;

import com.example.khadamat.data.remote.dto.BookingDtos.CountDto;
import com.example.khadamat.data.remote.dto.BookingDtos.NotificationDto;
import com.example.khadamat.data.remote.dto.PageDto;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface NotificationApi {

    @GET("api/notifications")
    Call<PageDto<NotificationDto>> list(@Query("page") int page, @Query("size") int size);

    @GET("api/notifications/unread-count")
    Call<CountDto> unreadCount();

    @PATCH("api/notifications/{id}/read")
    Call<Void> markRead(@Path("id") long id);

    @PATCH("api/notifications/read-all")
    Call<Void> markAllRead();
}
