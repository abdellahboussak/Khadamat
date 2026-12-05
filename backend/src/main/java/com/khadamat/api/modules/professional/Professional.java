/*
 * Projet : KHADAMAT
 * Fichier : Professional.java
 * Description : Entite JPA du profil d'un professionnel (table professionals)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.professional;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "professionals")
public class Professional {

    /** Meme identifiant que l'utilisateur (relation 1-1 avec users). */
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private String businessName;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(nullable = false)
    private int experienceYears = 0;

    private String cinEncrypted;
    private String photoPath;

    @Column(nullable = false)
    private String city;

    private String district;
    private BigDecimal latitude;
    private BigDecimal longitude;

    @Column(nullable = false)
    private int serviceRadiusKm = 15;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VerificationStatus verificationStatus = VerificationStatus.NOT_SUBMITTED;

    private String verificationNote;
    private LocalDateTime verifiedAt;

    @Column(nullable = false)
    private BigDecimal ratingAvg = BigDecimal.ZERO;

    @Column(nullable = false)
    private int ratingCount = 0;

    @Column(nullable = false)
    private int completedCount = 0;

    protected Professional() {
        // requis par JPA
    }

    public Professional(Long userId, String businessName, String city) {
        this.userId = userId;
        this.businessName = businessName;
        this.city = city;
    }

    public Long getUserId() { return userId; }
    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }
    public String getPhotoPath() { return photoPath; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public int getServiceRadiusKm() { return serviceRadiusKm; }
    public void setServiceRadiusKm(int serviceRadiusKm) { this.serviceRadiusKm = serviceRadiusKm; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus status) { this.verificationStatus = status; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public BigDecimal getRatingAvg() { return ratingAvg; }
    public int getRatingCount() { return ratingCount; }
    public int getCompletedCount() { return completedCount; }

    /** Utilise par le jeu de donnees de demonstration ; les avis reels les mettront a jour plus tard. */
    public void setStats(BigDecimal ratingAvg, int ratingCount, int completedCount) {
        this.ratingAvg = ratingAvg;
        this.ratingCount = ratingCount;
        this.completedCount = completedCount;
    }

    public String getCinEncrypted() { return cinEncrypted; }
    public void setCinEncrypted(String cinEncrypted) { this.cinEncrypted = cinEncrypted; }
    public String getVerificationNote() { return verificationNote; }
    public void setVerificationNote(String verificationNote) { this.verificationNote = verificationNote; }

    public void recordCompleted() {
        this.completedCount++;
    }

    public void setRating(BigDecimal ratingAvg, int ratingCount) {
        this.ratingAvg = ratingAvg;
        this.ratingCount = ratingCount;
    }
}
