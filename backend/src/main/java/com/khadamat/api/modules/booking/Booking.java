/*
 * Projet : KHADAMAT
 * Fichier : Booking.java
 * Description : Entite JPA d'une reservation (table bookings)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Column(name = "service_id", nullable = false)
    private Long serviceId;

    @Column(name = "address_id", nullable = false)
    private Long addressId;

    @Column(nullable = false)
    private LocalDateTime scheduledStart;

    @Column(nullable = false)
    private int durationMinutes;

    @Column(nullable = false)
    private LocalDateTime scheduledEnd;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private BigDecimal estimatedPrice;

    private BigDecimal finalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    private String cancelReason;

    @Enumerated(EnumType.STRING)
    private BookingActor cancelledBy;

    @Column(length = 4)
    private String startPin;

    @Column(nullable = false)
    private int pinAttempts = 0;

    /** Verrouillage optimiste : deux modifications simultanees de la meme reservation sont detectees. */
    @Version
    private int version;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected Booking() {
        // requis par JPA
    }

    public Booking(Long clientId, Long professionalId, Long serviceId, Long addressId, LocalDateTime start,
                   int durationMinutes, String description, BigDecimal estimatedPrice) {
        this.clientId = clientId;
        this.professionalId = professionalId;
        this.serviceId = serviceId;
        this.addressId = addressId;
        this.scheduledStart = start;
        this.durationMinutes = durationMinutes;
        this.scheduledEnd = start.plusMinutes(durationMinutes);
        this.description = description;
        this.estimatedPrice = estimatedPrice;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getClientId() { return clientId; }
    public Long getProfessionalId() { return professionalId; }
    public Long getServiceId() { return serviceId; }
    public Long getAddressId() { return addressId; }
    public LocalDateTime getScheduledStart() { return scheduledStart; }
    public int getDurationMinutes() { return durationMinutes; }
    public LocalDateTime getScheduledEnd() { return scheduledEnd; }
    public String getDescription() { return description; }
    public BigDecimal getEstimatedPrice() { return estimatedPrice; }
    public BigDecimal getFinalPrice() { return finalPrice; }
    public void setFinalPrice(BigDecimal finalPrice) { this.finalPrice = finalPrice; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
    public BookingActor getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(BookingActor cancelledBy) { this.cancelledBy = cancelledBy; }
    public String getStartPin() { return startPin; }
    public void setStartPin(String startPin) { this.startPin = startPin; }
    public int getPinAttempts() { return pinAttempts; }
    public void setPinAttempts(int pinAttempts) { this.pinAttempts = pinAttempts; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
