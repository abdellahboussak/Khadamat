/*
 * Projet : KHADAMAT
 * Fichier : ApiError.java
 * Description : Format unique des erreurs renvoyees par l'API
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.common;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Corps JSON de toutes les erreurs. Le champ "code" est stable : l'application Android
 * l'utilise pour afficher un message traduit (le message serveur n'est qu'indicatif).
 */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String code,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }

    public static ApiError of(int status, String code, String message, String path) {
        return new ApiError(LocalDateTime.now(), status, code, message, path, List.of());
    }
}
