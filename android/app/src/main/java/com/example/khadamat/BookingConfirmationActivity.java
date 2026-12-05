/*
 * Projet : KHADAMAT
 * Fichier : BookingConfirmationActivity.java
 * Description : Ecran professionnel : demandes de service recues (accepter, refuser, suivre les interventions)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat;

public class BookingConfirmationActivity extends BaseBookingListActivity {

    @Override
    protected boolean incoming() {
        return true;
    }
}
