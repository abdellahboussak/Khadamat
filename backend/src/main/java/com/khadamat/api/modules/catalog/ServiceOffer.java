/*
 * Projet : KHADAMAT
 * Fichier : ServiceOffer.java
 * Description : Entite JPA d'un service propose par un professionnel (table services)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "services")
public class ServiceOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Column(name = "category_id", nullable = false)
    private Integer categoryId;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private BigDecimal priceMin;

    private BigDecimal priceMax;

    @Column(nullable = false)
    private int durationMinutes = 60;

    private String photoPath;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected ServiceOffer() {
        // requis par JPA
    }

    public ServiceOffer(Long professionalId, Integer categoryId, String title, String description,
                        BigDecimal priceMin, BigDecimal priceMax, int durationMinutes) {
        this.professionalId = professionalId;
        this.categoryId = categoryId;
        this.title = title;
        this.description = description;
        this.priceMin = priceMin;
        this.priceMax = priceMax;
        this.durationMinutes = durationMinutes;
    }

    public Long getId() { return id; }
    public Long getProfessionalId() { return professionalId; }
    public Integer getCategoryId() { return categoryId; }
    public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPriceMin() { return priceMin; }
    public void setPriceMin(BigDecimal priceMin) { this.priceMin = priceMin; }
    public BigDecimal getPriceMax() { return priceMax; }
    public void setPriceMax(BigDecimal priceMax) { this.priceMax = priceMax; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
