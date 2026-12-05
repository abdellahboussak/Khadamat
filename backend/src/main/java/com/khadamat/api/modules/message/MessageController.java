/*
 * Projet : KHADAMAT
 * Fichier : MessageController.java
 * Description : Endpoints /api/bookings/{id}/messages
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.message;

import com.khadamat.api.modules.message.MessageService.MessageResponse;
import com.khadamat.api.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings/{bookingId}/messages")
@PreAuthorize("hasAnyRole('CLIENT','PROFESSIONAL')")
public class MessageController {

    public record SendRequest(@NotBlank(message = "Le message est vide") @Size(max = 1000) String body) {
    }

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public List<MessageResponse> list(@AuthenticationPrincipal UserPrincipal principal,
                                      @PathVariable Long bookingId,
                                      @RequestParam(required = false, defaultValue = "0") Long afterId) {
        return messageService.list(principal.id(), bookingId, afterId);
    }

    @PostMapping
    public ResponseEntity<MessageResponse> send(@AuthenticationPrincipal UserPrincipal principal,
                                                @PathVariable Long bookingId, @Valid @RequestBody SendRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.send(principal.id(), bookingId, request.body()));
    }
}
