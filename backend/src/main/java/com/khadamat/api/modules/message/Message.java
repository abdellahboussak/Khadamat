/*
 * Projet : KHADAMAT
 * Fichier : Message.java
 * Description : Entite JPA d'un message entre client et professionnel (table messages)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.message;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "sender_id", nullable = false)
    private Long senderId;

    @Column(nullable = false, length = 1000)
    private String body;

    @Column(nullable = false)
    private LocalDateTime sentAt = LocalDateTime.now();

    private LocalDateTime readAt;

    protected Message() {
        // requis par JPA
    }

    public Message(Long bookingId, Long senderId, String body) {
        this.bookingId = bookingId;
        this.senderId = senderId;
        this.body = body;
    }

    public Long getId() { return id; }
    public Long getSenderId() { return senderId; }
    public String getBody() { return body; }
    public LocalDateTime getSentAt() { return sentAt; }
    public LocalDateTime getReadAt() { return readAt; }
}
