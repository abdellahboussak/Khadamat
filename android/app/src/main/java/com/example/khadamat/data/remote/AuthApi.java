/*
 * Projet : KHADAMAT
 * Fichier : AuthApi.java
 * Description : Interface Retrofit des endpoints /api/auth
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote;

import com.example.khadamat.data.remote.dto.LoginRequest;
import com.example.khadamat.data.remote.dto.RefreshRequest;
import com.example.khadamat.data.remote.dto.RegisterRequest;
import com.example.khadamat.data.remote.dto.TokenDto;
import com.example.khadamat.data.remote.dto.UserDto;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface AuthApi {

    @POST("api/auth/register")
    Call<UserDto> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<TokenDto> login(@Body LoginRequest request);

    @POST("api/auth/refresh")
    Call<TokenDto> refresh(@Body RefreshRequest request);

    @POST("api/auth/logout")
    Call<Void> logout(@Body RefreshRequest request);
}
