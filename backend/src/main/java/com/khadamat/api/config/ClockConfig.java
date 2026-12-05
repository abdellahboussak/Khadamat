/*
 * Projet : KHADAMAT
 * Fichier : ClockConfig.java
 * Description : Horloge injectable (permet de tester les creneaux avec une date fixe)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
