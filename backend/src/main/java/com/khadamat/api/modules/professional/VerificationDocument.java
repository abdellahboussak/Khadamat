/*
 * Projet : KHADAMAT
 * Fichier : VerificationDocument.java
 * Description : Entite JPA des photos de verification (carte d'identite et selfie, chiffrees) d'un professionnel
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.professional;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "verification_documents")
public class VerificationDocument {

    /** Meme identifiant que le professionnel (relation 1-1). */
    @Id
    @Column(name = "professional_id")
    private Long professionalId;

    @Column(name = "card_name", nullable = false)
    private String cardName;

    /** Octets chiffres : IV (12) + image chiffree + tag GCM. */
    @Column(name = "card_image", nullable = false)
    private byte[] cardImage;

    @Column(name = "selfie_image", nullable = false)
    private byte[] selfieImage;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt = LocalDateTime.now();

    protected VerificationDocument() {
    }

    public VerificationDocument(Long professionalId, String cardName, byte[] cardImage, byte[] selfieImage) {
        this.professionalId = professionalId;
        this.cardName = cardName;
        this.cardImage = cardImage;
        this.selfieImage = selfieImage;
    }

    public Long getProfessionalId() { return professionalId; }
    public String getCardName() { return cardName; }
    public byte[] getCardImage() { return cardImage; }
    public byte[] getSelfieImage() { return selfieImage; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
}
