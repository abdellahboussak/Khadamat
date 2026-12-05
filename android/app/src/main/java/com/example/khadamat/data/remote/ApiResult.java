/*
 * Projet : KHADAMAT
 * Fichier : ApiResult.java
 * Description : Interface de retour (succes ou code d'erreur) des appels reseau
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.data.remote;

public interface ApiResult<T> {

    void onSuccess(T data);

    /** code = champ "code" de l'API (ex. EMAIL_ALREADY_USED) ou NETWORK_ERROR. */
    void onError(String code);
}
