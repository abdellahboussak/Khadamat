/*
 * Projet : KHADAMAT
 * Fichier : RefreshRequest.java
 * Description : Corps de /api/auth/refresh et /api/auth/logout
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote.dto;

public class RefreshRequest {
    public final String refreshToken;

    public RefreshRequest(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
