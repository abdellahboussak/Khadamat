/*
 * Projet : KHADAMAT
 * Fichier : BookingController.java
 * Description : Endpoints /api/bookings : creation, listes, detail, actions sur le statut
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import com.khadamat.api.common.PageResponse;
import com.khadamat.api.modules.booking.BookingDtos.AcceptRequest;
import com.khadamat.api.modules.booking.BookingDtos.BookingCreateRequest;
import com.khadamat.api.modules.booking.BookingDtos.BookingResponse;
import com.khadamat.api.modules.booking.BookingDtos.ReasonRequest;
import com.khadamat.api.modules.booking.BookingDtos.StartRequest;
import com.khadamat.api.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<BookingResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                                  @Valid @RequestBody BookingCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(principal.id(), request));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public PageResponse<BookingResponse> mine(@AuthenticationPrincipal UserPrincipal principal,
                                              @RequestParam(required = false) List<BookingStatus> status,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return bookingService.listMine(principal.id(), status, page, size);
    }

    @GetMapping("/incoming")
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public PageResponse<BookingResponse> incoming(@AuthenticationPrincipal UserPrincipal principal,
                                                  @RequestParam(required = false) List<BookingStatus> status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return bookingService.listIncoming(principal.id(), status, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT','PROFESSIONAL')")
    public BookingResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return bookingService.get(principal.id(), id);
    }

    @PatchMapping("/{id}/accept")
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public BookingResponse accept(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                  @Valid @RequestBody AcceptRequest request) {
        return bookingService.accept(principal.id(), id, request);
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public BookingResponse reject(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                  @Valid @RequestBody(required = false) ReasonRequest request) {
        return bookingService.reject(principal.id(), id, request == null ? null : request.reason());
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CLIENT','PROFESSIONAL')")
    public BookingResponse cancel(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                  @Valid @RequestBody(required = false) ReasonRequest request) {
        return bookingService.cancel(principal.id(), id, request == null ? null : request.reason());
    }

    @PatchMapping("/{id}/start")
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public BookingResponse start(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                 @Valid @RequestBody StartRequest request) {
        return bookingService.start(principal.id(), id, request.pin());
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('PROFESSIONAL')")
    public BookingResponse complete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return bookingService.complete(principal.id(), id);
    }
}
