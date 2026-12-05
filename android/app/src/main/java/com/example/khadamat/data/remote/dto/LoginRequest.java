/*
 * Projet : KHADAMAT
 * Fichier : LoginRequest.java
 * Description : Corps de POST /api/auth/login
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote.dto;

public class LoginRequest {
    public final String email;
    public final String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
