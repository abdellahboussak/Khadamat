/*
 * Projet : KHADAMAT
 * Fichier : AuthViewModel.java
 * Description : ViewModel de connexion et d'inscription (survit a la rotation de l'ecran)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.viewmodel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.khadamat.core.AppContainer;
import com.example.khadamat.data.remote.ApiResult;
import com.example.khadamat.data.remote.dto.RegisterRequest;
import com.example.khadamat.data.remote.dto.TokenDto;
import com.example.khadamat.data.remote.dto.UserDto;
import com.example.khadamat.data.repository.AuthRepository;

public class AuthViewModel extends ViewModel {

    private final AuthRepository repository = AppContainer.get().auth;

    public final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    public final MutableLiveData<UserDto> loggedInUser = new MutableLiveData<>();
    public final MutableLiveData<Boolean> registered = new MutableLiveData<>();
    public final MutableLiveData<String> error = new MutableLiveData<>();

    public void login(String email, String password) {
        loading.setValue(true);
        repository.login(email, password, new ApiResult<TokenDto>() {
            @Override
            public void onSuccess(TokenDto data) {
                loading.setValue(false);
                loggedInUser.setValue(data.user);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    public void register(RegisterRequest request) {
        loading.setValue(true);
        repository.register(request, new ApiResult<UserDto>() {
            @Override
            public void onSuccess(UserDto data) {
                loading.setValue(false);
                registered.setValue(true);
            }

            @Override
            public void onError(String code) {
                loading.setValue(false);
                error.setValue(code);
            }
        });
    }

    // Les evenements (connexion reussie, erreur...) sont "consommes" par l'ecran pour ne pas etre rejoues apres une rotation.
    public void clearLoggedInUser() {
        loggedInUser.setValue(null);
    }

    public void clearRegistered() {
        registered.setValue(null);
    }

    public void clearError() {
        error.setValue(null);
    }
}
