/*
 * Projet : KHADAMAT
 * Fichier : SchedulingConfig.java
 * Description : Active les taches planifiees (@Scheduled)
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class SchedulingConfig {
}
