/*
 * Projet : KHADAMAT
 * Fichier : Category.java
 * Description : Entite JPA d'une categorie de service (table categories)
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

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String nameFr;

    private String nameAr;
    private String description;
    private String icon;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected Category() {
        // requis par JPA
    }

    public Integer getId() { return id; }
    public String getNameFr() { return nameFr; }
    public String getNameAr() { return nameAr; }
    public String getDescription() { return description; }
    public String getIcon() { return icon; }
    public boolean isActive() { return active; }
}
