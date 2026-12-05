/*
 * Projet : KHADAMAT
 * Fichier : ExtraDtos.java
 * Description : Objets reseau : messagerie, signalement, assistant, mise a jour du profil
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote.dto;

public final class ExtraDtos {

    private ExtraDtos() {
    }

    public static class MessageDto {
        public Long id;
        public Long senderId;
        public boolean mine;
        public String body;
        public String sentAt;
        public boolean read;
    }

    public static class SendMessageRequest {
        public final String body;

        public SendMessageRequest(String body) {
            this.body = body;
        }
    }

    public static class ReportRequest {
        public final long bookingId;
        public final String kind;    // COMPLAINT ou REPORT
        public final String reason;  // NO_SHOW, BAD_QUALITY, PRICE_DISPUTE, INAPPROPRIATE, FRAUD, OTHER
        public final String details;

        public ReportRequest(long bookingId, String kind, String reason, String details) {
            this.bookingId = bookingId;
            this.kind = kind;
            this.reason = reason;
            this.details = details;
        }
    }

    public static class ReportDto {
        public Long id;
        public String status;
    }

    public static class AssistantRequest {
        public final String text;

        public AssistantRequest(String text) {
            this.text = text;
        }
    }

    public static class AssistantResponse {
        public Integer categoryId;
        public String categoryName;
        public boolean urgent;
        public String date;
    }

    public static class ProfileUpdateRequest {
        public final String businessName;
        public final String bio;
        public final Integer experienceYears;
        public final String city;
        public final String district;
        public final Double latitude;
        public final Double longitude;
        public final Integer serviceRadiusKm;

        public ProfileUpdateRequest(String businessName, String bio, Integer experienceYears, String city,
                                    String district, Double latitude, Double longitude, Integer serviceRadiusKm) {
            this.businessName = businessName;
            this.bio = bio;
            this.experienceYears = experienceYears;
            this.city = city;
            this.district = district;
            this.latitude = latitude;
            this.longitude = longitude;
            this.serviceRadiusKm = serviceRadiusKm;
        }
    }
}
