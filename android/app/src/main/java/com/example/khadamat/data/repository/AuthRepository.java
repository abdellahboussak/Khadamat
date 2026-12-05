/*
 * Projet : KHADAMAT
 * Fichier : AuthRepository.java
 * Description : Acces aux endpoints d'authentification et gestion de la session
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.repository;

import com.example.khadamat.core.SessionManager;
import com.example.khadamat.data.remote.ApiCallback;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.AuthApi;
import com.example.khadamat.data.remote.dto.LoginRequest;
import com.example.khadamat.data.remote.dto.RefreshRequest;
import com.example.khadamat.data.remote.dto.RegisterRequest;
import com.example.khadamat.data.remote.dto.TokenDto;
import com.example.khadamat.data.remote.dto.UserDto;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {

    private final AuthApi api;
    private final SessionManager session;

    public AuthRepository(AuthApi api, SessionManager session) {
        this.api = api;
        this.session = session;
    }

    public void login(String email, String password, final ApiResult<TokenDto> result) {
        api.login(new LoginRequest(email, password)).enqueue(new ApiCallback<TokenDto>(new ApiResult<TokenDto>() {
            @Override
            public void onSuccess(TokenDto data) {
                session.saveTokens(data); // la session est enregistree avant de prevenir l'ecran
                result.onSuccess(data);
            }

            @Override
            public void onError(String code) {
                result.onError(code);
            }
        }));
    }

    public void register(RegisterRequest request, ApiResult<UserDto> result) {
        api.register(request).enqueue(new ApiCallback<UserDto>(result));
    }

    /** Efface la session locale immediatement, puis revoque le refresh token cote serveur (sans attendre). */
    public void logout() {
        String refreshToken = session.getRefreshToken();
        session.clear();
        if (refreshToken != null) {
            api.logout(new RefreshRequest(refreshToken)).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    // rien a faire : la session locale est deja supprimee
                }

                @Override
                public void onFailure(Call<Void> call, Throwable t) {
                    // idem : le refresh token expirera tout seul
                }
            });
        }
    }
}
