/*
 * Projet : KHADAMAT
 * Fichier : BookingRepository.java
 * Description : Acces aux reservations et aux evaluations
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.repository;

import com.example.khadamat.data.remote.ApiCallback;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.BookingApi;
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

public class BookingRepository {

    private final BookingApi api;

    public BookingRepository(BookingApi api) {
        this.api = api;
    }

    public void create(BookingCreateRequest request, ApiResult<BookingDto> result) {
        api.create(request).enqueue(new ApiCallback<BookingDto>(result));
    }

    /** statuses = null : tous les statuts. incoming = true : demandes recues (professionnel). */
    public void list(boolean incoming, List<String> statuses, int page, int size,
                     ApiResult<PageDto<BookingDto>> result) {
        (incoming ? api.incoming(statuses, page, size) : api.my(statuses, page, size))
                .enqueue(new ApiCallback<PageDto<BookingDto>>(result));
    }

    public void get(long id, ApiResult<BookingDto> result) {
        api.get(id).enqueue(new ApiCallback<BookingDto>(result));
    }

    public void accept(long id, double finalPrice, ApiResult<BookingDto> result) {
        api.accept(id, new AcceptRequest(finalPrice)).enqueue(new ApiCallback<BookingDto>(result));
    }

    public void reject(long id, String reason, ApiResult<BookingDto> result) {
        api.reject(id, new ReasonRequest(reason)).enqueue(new ApiCallback<BookingDto>(result));
    }

    public void cancel(long id, String reason, ApiResult<BookingDto> result) {
        api.cancel(id, new ReasonRequest(reason)).enqueue(new ApiCallback<BookingDto>(result));
    }

    public void start(long id, String pin, ApiResult<BookingDto> result) {
        api.start(id, new StartRequest(pin)).enqueue(new ApiCallback<BookingDto>(result));
    }

    public void complete(long id, ApiResult<BookingDto> result) {
        api.complete(id).enqueue(new ApiCallback<BookingDto>(result));
    }

    public void review(long bookingId, int rating, String comment, ApiResult<ReviewDto> result) {
        api.review(new ReviewRequest(bookingId, rating, comment)).enqueue(new ApiCallback<ReviewDto>(result));
    }

    public void reviews(long professionalId, int page, int size, ApiResult<PageDto<ReviewDto>> result) {
        api.reviews(professionalId, page, size).enqueue(new ApiCallback<PageDto<ReviewDto>>(result));
    }

    public void messages(long bookingId, long afterId, ApiResult<List<MessageDto>> result) {
        api.messages(bookingId, afterId).enqueue(new ApiCallback<List<MessageDto>>(result));
    }

    public void sendMessage(long bookingId, String body, ApiResult<MessageDto> result) {
        api.sendMessage(bookingId, new SendMessageRequest(body)).enqueue(new ApiCallback<MessageDto>(result));
    }

    public void report(long bookingId, String kind, String reason, String details, ApiResult<ReportDto> result) {
        api.report(new ReportRequest(bookingId, kind, reason, details)).enqueue(new ApiCallback<ReportDto>(result));
    }
}
