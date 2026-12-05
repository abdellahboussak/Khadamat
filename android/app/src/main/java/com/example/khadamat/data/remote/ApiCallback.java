/*
 * Projet : KHADAMAT
 * Fichier : ApiCallback.java
 * Description : Adaptateur Retrofit Callback vers ApiResult (execute sur le thread principal)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote;

import com.example.khadamat.core.ErrorMapper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ApiCallback<T> implements Callback<T> {

    private final ApiResult<T> result;

    public ApiCallback(ApiResult<T> result) {
        this.result = result;
    }

    @Override
    public void onResponse(Call<T> call, Response<T> response) {
        if (response.isSuccessful()) {
            result.onSuccess(response.body());
        } else {
            result.onError(ErrorMapper.codeFrom(response));
        }
    }

    @Override
    public void onFailure(Call<T> call, Throwable t) {
        result.onError("NETWORK_ERROR");
    }
}
