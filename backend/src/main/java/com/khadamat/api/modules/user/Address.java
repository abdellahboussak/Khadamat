/*
 * Projet : KHADAMAT
 * Fichier : Address.java
 * Description : Entite JPA d'une adresse (table addresses)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "addresses")
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String label = "Domicile";

    @Column(nullable = false)
    private String line1;

    private String district;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String country = "Maroc";

    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress = false;

    protected Address() {
        // requis par JPA
    }

    public Address(Long userId, String line1, String district, String city) {
        this.userId = userId;
        this.line1 = line1;
        this.district = district;
        this.city = city;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getLine1() { return line1; }
    public String getDistrict() { return district; }
    public String getCity() { return city; }
}
