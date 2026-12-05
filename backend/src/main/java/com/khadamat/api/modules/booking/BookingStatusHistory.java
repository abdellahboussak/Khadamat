/*
 * Projet : KHADAMAT
 * Fichier : BookingStatusHistory.java
 * Description : Entite de la trace des changements de statut (table booking_status_history)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "booking_status_history")
public class BookingStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    private String fromStatus;

    @Column(nullable = false)
    private String toStatus;

    /** null = changement fait par le systeme (ex. expiration automatique). */
    private Long changedBy;

    private String note;

    @Column(nullable = false)
    private LocalDateTime changedAt = LocalDateTime.now();

    protected BookingStatusHistory() {
        // requis par JPA
    }

    public BookingStatusHistory(Long bookingId, String fromStatus, String toStatus, Long changedBy, String note) {
        this.bookingId = bookingId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.note = note;
    }
}
