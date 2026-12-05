/*
 * Projet : KHADAMAT
 * Fichier : TokenDto.java
 * Description : Reponse de connexion et de rafraichissement (jetons et utilisateur)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote.dto;

public class TokenDto {
    public String accessToken;
    public String refreshToken;
    public String tokenType;
    public long expiresInSeconds;
    public UserDto user;
}
