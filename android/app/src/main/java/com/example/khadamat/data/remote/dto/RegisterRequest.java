/*
 * Projet : KHADAMAT
 * Fichier : RegisterRequest.java
 * Description : Corps de POST /api/auth/register
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote.dto;

public class RegisterRequest {
    public final String role;
    public final String firstName;
    public final String lastName;
    public final String email;
    public final String phone;
    public final String password;
    public final String businessName;
    public final String city;

    public RegisterRequest(String role, String firstName, String lastName, String email, String phone,
                           String password, String businessName, String city) {
        this.role = role;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.businessName = businessName;
        this.city = city;
    }
}
