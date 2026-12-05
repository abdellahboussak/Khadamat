/*
 * Projet : KHADAMAT
 * Fichier : Review.java
 * Description : Entite JPA d'une evaluation (table reviews)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Column(nullable = false)
    private int rating;

    private String comment;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Review() {
        // requis par JPA
    }

    public Review(Long bookingId, Long clientId, Long professionalId, int rating, String comment) {
        this.bookingId = bookingId;
        this.clientId = clientId;
        this.professionalId = professionalId;
        this.rating = rating;
        this.comment = comment;
    }

    public Long getId() { return id; }
    public Long getBookingId() { return bookingId; }
    public Long getClientId() { return clientId; }
    public Long getProfessionalId() { return professionalId; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
