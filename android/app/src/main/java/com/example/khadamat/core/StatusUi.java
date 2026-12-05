/*
 * Projet : KHADAMAT
 * Fichier : StatusUi.java
 * Description : Libelles et couleurs des statuts de reservation
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.core;

import com.example.khadamat.R;

public final class StatusUi {

    private StatusUi() {
    }

    public static int labelRes(String status) {
        if (status == null) {
            return R.string.status_pending;
        }
        switch (status) {
            case "ACCEPTED":
                return R.string.status_accepted;
            case "REJECTED":
                return R.string.status_refused;
            case "CANCELLED":
                return R.string.status_cancelled;
            case "IN_PROGRESS":
                return R.string.status_in_progress;
            case "COMPLETED":
                return R.string.status_completed;
            default:
                return R.string.status_pending;
        }
    }

    public static int colorRes(String status) {
        if (status == null) {
            return R.color.st_pending;
        }
        switch (status) {
            case "ACCEPTED":
                return R.color.st_accepted;
            case "IN_PROGRESS":
                return R.color.st_progress;
            case "COMPLETED":
                return R.color.st_completed;
            case "REJECTED":
            case "CANCELLED":
                return R.color.st_cancelled;
            default:
                return R.color.st_pending;
        }
    }
}
