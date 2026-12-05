/*
 * Projet : KHADAMAT
 * Fichier : KhadamatApp.java
 * Description : Classe Application : initialise le conteneur de dependances au lancement
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.example.khadamat;

import android.app.Application;

import com.example.khadamat.core.AppContainer;

public class KhadamatApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppContainer.init(this);
    }
}
