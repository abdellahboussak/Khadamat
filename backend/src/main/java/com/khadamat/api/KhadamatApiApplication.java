/*
 * Projet : KHADAMAT
 * Fichier : KhadamatApiApplication.java
 * Description : Point d'entree de l'API Khadamat (Spring Boot)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class KhadamatApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(KhadamatApiApplication.class, args);
    }
}
