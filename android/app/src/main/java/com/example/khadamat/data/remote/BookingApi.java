/*
 * Projet : KHADAMAT
 * Fichier : BookingApi.java
 * Description : Interface Retrofit : reservations et evaluations
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote;

import com.example.khadamat.data.remote.dto.BookingDtos.AcceptRequest;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingCreateRequest;
import com.example.khadamat.data.remote.dto.BookingDtos.BookingDto;
import com.example.khadamat.data.remote.dto.BookingDtos.ReasonRequest;
import com.example.khadamat.data.remote.dto.BookingDtos.ReviewDto;
import com.example.khadamat.data.remote.dto.BookingDtos.ReviewRequest;
import com.example.khadamat.data.remote.dto.BookingDtos.StartRequest;
import com.example.khadamat.data.remote.dto.ExtraDtos.MessageDto;
import com.example.khadamat.data.remote.dto.ExtraDtos.ReportDto;
import com.example.khadamat.data.remote.dto.ExtraDtos.ReportRequest;
import com.example.khadamat.data.remote.dto.ExtraDtos.SendMessageRequest;
import com.example.khadamat.data.remote.dto.PageDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface BookingApi {

    @POST("api/bookings")
    Call<BookingDto> create(@Body BookingCreateRequest request);

    @GET("api/bookings/my")
    Call<PageDto<BookingDto>> my(@Query("status") List<String> status, @Query("page") int page, @Query("size") int size);

    @GET("api/bookings/incoming")
    Call<PageDto<BookingDto>> incoming(@Query("status") List<String> status, @Query("page") int page,
                                       @Query("size") int size);

    @GET("api/bookings/{id}")
    Call<BookingDto> get(@Path("id") long id);

    @PATCH("api/bookings/{id}/accept")
    Call<BookingDto> accept(@Path("id") long id, @Body AcceptRequest request);

    @PATCH("api/bookings/{id}/reject")
    Call<BookingDto> reject(@Path("id") long id, @Body ReasonRequest request);

    @PATCH("api/bookings/{id}/cancel")
    Call<BookingDto> cancel(@Path("id") long id, @Body ReasonRequest request);

    @PATCH("api/bookings/{id}/start")
    Call<BookingDto> start(@Path("id") long id, @Body StartRequest request);

    @PATCH("api/bookings/{id}/complete")
    Call<BookingDto> complete(@Path("id") long id);

    @POST("api/reviews")
    Call<ReviewDto> review(@Body ReviewRequest request);

    @GET("api/professionals/{id}/reviews")
    Call<PageDto<ReviewDto>> reviews(@Path("id") long professionalId, @Query("page") int page, @Query("size") int size);

    @GET("api/bookings/{id}/messages")
    Call<List<MessageDto>> messages(@Path("id") long bookingId, @Query("afterId") long afterId);

    @POST("api/bookings/{id}/messages")
    Call<MessageDto> sendMessage(@Path("id") long bookingId, @Body SendMessageRequest request);

    @POST("api/reports")
    Call<ReportDto> report(@Body ReportRequest request);
}
