/*
 * Projet : KHADAMAT
 * Fichier : BusinessException.java
 * Description : Exception metier convertie en reponse HTTP avec un code stable
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.common;

import org.springframework.http.HttpStatus;

public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public BusinessException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
