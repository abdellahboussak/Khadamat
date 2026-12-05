/*
 * Projet : KHADAMAT
 * Fichier : BookingDtos.java
 * Description : Objets reseau des reservations, evaluations, notifications et verification
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote.dto;

public final class BookingDtos {

    private BookingDtos() {
    }

    public static class AddressInput {
        public final String line1;
        public final String district;
        public final String city;

        public AddressInput(String line1, String district, String city) {
            this.line1 = line1;
            this.district = district;
            this.city = city;
        }
    }

    public static class BookingCreateRequest {
        public final long professionalId;
        public final long serviceId;
        public final String date;   // 2026-12-02
        public final String time;   // 10:00
        public final String description;
        public final AddressInput address;

        public BookingCreateRequest(long professionalId, long serviceId, String date, String time,
                                    String description, AddressInput address) {
            this.professionalId = professionalId;
            this.serviceId = serviceId;
            this.date = date;
            this.time = time;
            this.description = description;
            this.address = address;
        }
    }

    public static class AcceptRequest {
        public final double finalPrice;

        public AcceptRequest(double finalPrice) {
            this.finalPrice = finalPrice;
        }
    }

    public static class ReasonRequest {
        public final String reason;

        public ReasonRequest(String reason) {
            this.reason = reason;
        }
    }

    public static class StartRequest {
        public final String pin;

        public StartRequest(String pin) {
            this.pin = pin;
        }
    }

    public static class VerificationRequest {
        public final String cin;

        public VerificationRequest(String cin) {
            this.cin = cin;
        }
    }

    public static class ReviewRequest {
        public final long bookingId;
        public final int rating;
        public final String comment;

        public ReviewRequest(long bookingId, int rating, String comment) {
            this.bookingId = bookingId;
            this.rating = rating;
            this.comment = comment;
        }
    }

    public static class BookingDto {
        public Long id;
        public String status;
        public Long serviceId;
        public String serviceTitle;
        public Long professionalId;
        public Long clientId;
        public String counterpartName;
        public String counterpartPhone;
        public String scheduledStart;
        public String scheduledEnd;
        public int durationMinutes;
        public String address;
        public String description;
        public Double estimatedPrice;
        public Double finalPrice;
        public String startPin;
        public String cancelReason;
        public String cancelledBy;
        public String createdAt;
        public boolean canReview;
        public String priceVerdict;
    }

    public static class ReviewDto {
        public Long id;
        public Long bookingId;
        public int rating;
        public String comment;
        public String authorName;
        public String createdAt;
    }

    public static class NotificationDto {
        public Long id;
        public String type;
        public String title;
        public String body;
        public Long bookingId;
        public boolean read;
        public String createdAt;
    }

    public static class CountDto {
        public long count;
    }
}
