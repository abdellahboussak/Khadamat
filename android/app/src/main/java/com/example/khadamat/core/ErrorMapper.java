/*
 * Projet : KHADAMAT
 * Fichier : ErrorMapper.java
 * Description : Transforme les codes d'erreur du serveur en messages francais (strings.xml)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat.core;

import com.example.khadamat.R;
import com.example.khadamat.data.remote.dto.ApiErrorDto;
import com.google.gson.Gson;

import retrofit2.Response;

public final class ErrorMapper {

    private ErrorMapper() {
    }

    /** Lit le champ "code" du JSON d'erreur renvoye par l'API. */
    public static String codeFrom(Response<?> response) {
        try {
            if (response.errorBody() != null) {
                ApiErrorDto error = new Gson().fromJson(response.errorBody().string(), ApiErrorDto.class);
                if (error != null && error.code != null) {
                    return error.code;
                }
            }
        } catch (Exception ignored) {
            // corps illisible : on retombe sur le code HTTP
        }
        return response.code() == 401 ? "UNAUTHORIZED" : "UNKNOWN";
    }

    public static int messageRes(String code) {
        if (code == null) {
            return R.string.err_generic;
        }
        switch (code) {
            case "NETWORK_ERROR":
                return R.string.err_network;
            case "UNAUTHORIZED":
            case "INVALID_REFRESH_TOKEN":
                return R.string.err_unauthorized;
            case "INVALID_CREDENTIALS":
                return R.string.err_invalid_credentials;
            case "ACCOUNT_LOCKED":
                return R.string.err_account_locked;
            case "ACCOUNT_SUSPENDED":
                return R.string.err_account_suspended;
            case "EMAIL_ALREADY_USED":
                return R.string.err_email_used;
            case "PHONE_ALREADY_USED":
                return R.string.err_phone_used;
            case "WEAK_PASSWORD":
                return R.string.err_weak_password;
            case "CITY_REQUIRED":
                return R.string.err_city_required;
            case "VALIDATION_ERROR":
            case "BAD_REQUEST":
                return R.string.err_validation;
            case "FORBIDDEN":
                return R.string.err_forbidden;
            case "NOT_FOUND":
            case "PROFESSIONAL_NOT_FOUND":
            case "SERVICE_NOT_FOUND":
                return R.string.err_not_found;
            case "CATEGORY_NOT_FOUND":
                return R.string.err_category_invalid;
            case "INVALID_PRICE_RANGE":
                return R.string.err_price_range;
            case "SLOT_UNAVAILABLE":
                return R.string.err_slot_unavailable;
            case "BOOKING_ALREADY_EXISTS":
                return R.string.err_booking_exists;
            case "BOOKING_NOT_FOUND":
                return R.string.err_not_found;
            case "INVALID_STATUS_TRANSITION":
            case "CONCURRENT_UPDATE":
                return R.string.err_state_changed;
            case "REASON_REQUIRED":
                return R.string.err_reason_required;
            case "INVALID_PIN":
                return R.string.err_invalid_pin;
            case "PIN_LOCKED":
                return R.string.err_pin_locked;
            case "NOT_TODAY":
                return R.string.err_not_today;
            case "BOOKING_IN_THE_PAST":
                return R.string.err_in_the_past;
            case "BOOKING_NOT_COMPLETED":
                return R.string.err_not_completed;
            case "REVIEW_ALREADY_EXISTS":
                return R.string.err_review_exists;
            case "INVALID_CIN":
                return R.string.err_invalid_cin;
            case "INVALID_CARD_NAME":
                return R.string.err_invalid_card_name;
            case "INVALID_IMAGE":
                return R.string.err_invalid_image;
            case "VERIFICATION_NOT_ALLOWED":
                return R.string.err_verification_not_allowed;
            case "DATE_TOO_FAR":
                return R.string.err_date_too_far;
            case "CHAT_CLOSED":
                return R.string.err_chat_closed;
            case "INVALID_MESSAGE":
                return R.string.err_invalid_message;
            default:
                return R.string.err_generic;
        }
    }
}
