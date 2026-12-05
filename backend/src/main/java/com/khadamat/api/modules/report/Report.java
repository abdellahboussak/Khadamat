/*
 * Projet : KHADAMAT
 * Fichier : Report.java
 * Description : Entite JPA d'un signalement ou d'une reclamation (table reports)
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "reports")
public class Report {

    public enum Kind { COMPLAINT, REPORT }

    public enum Status { OPEN, IN_REVIEW, CLOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reporter_id", nullable = false)
    private Long reporterId;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "reported_user_id")
    private Long reportedUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Kind kind;

    @Column(nullable = false)
    private String reason;

    @Column(length = 1000)
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.OPEN;

    private String adminNote;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime closedAt;

    protected Report() {
        // requis par JPA
    }

    public Report(Long reporterId, Long bookingId, Long reportedUserId, Kind kind, String reason, String details) {
        this.reporterId = reporterId;
        this.bookingId = bookingId;
        this.reportedUserId = reportedUserId;
        this.kind = kind;
        this.reason = reason;
        this.details = details;
    }

    public Long getId() { return id; }
    public Long getReporterId() { return reporterId; }
    public Long getBookingId() { return bookingId; }
    public Long getReportedUserId() { return reportedUserId; }
    public Kind getKind() { return kind; }
    public String getReason() { return reason; }
    public String getDetails() { return details; }
    public Status getStatus() { return status; }
    public String getAdminNote() { return adminNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }

    public void review(Status newStatus, String note) {
        this.status = newStatus;
        this.adminNote = note;
        this.closedAt = newStatus == Status.CLOSED ? LocalDateTime.now() : null;
    }
}
