/*
 * Projet : KHADAMAT
 * Fichier : SessionManager.java
 * Description : Stockage de la session (jetons et identite) dans des SharedPreferences privees
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.core;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.khadamat.data.remote.dto.TokenDto;

public class SessionManager {

    private static final String PREFS = "khadamat_session";
    private static final String K_ACCESS = "access_token";
    private static final String K_REFRESH = "refresh_token";
    private static final String K_ROLE = "role";
    private static final String K_FIRST_NAME = "first_name";
    private static final String K_EMAIL = "email";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void saveTokens(TokenDto tokens) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(K_ACCESS, tokens.accessToken);
        editor.putString(K_REFRESH, tokens.refreshToken);
        if (tokens.user != null) {
            editor.putString(K_ROLE, tokens.user.role);
            editor.putString(K_FIRST_NAME, tokens.user.firstName);
            editor.putString(K_EMAIL, tokens.user.email);
        }
        editor.apply();
    }

    public String getAccessToken() {
        return prefs.getString(K_ACCESS, null);
    }

    public String getRefreshToken() {
        return prefs.getString(K_REFRESH, null);
    }

    public String getRole() {
        return prefs.getString(K_ROLE, null);
    }

    public String getFirstName() {
        return prefs.getString(K_FIRST_NAME, "");
    }

    public String getEmail() {
        return prefs.getString(K_EMAIL, "");
    }

    public boolean isLoggedIn() {
        return getRefreshToken() != null;
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
