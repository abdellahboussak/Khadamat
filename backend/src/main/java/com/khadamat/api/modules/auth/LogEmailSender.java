/*
 * Projet : KHADAMAT
 * Fichier : LogEmailSender.java
 * Description : Implementation provisoire : journalise au lieu d'envoyer un email
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LogEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LogEmailSender.class);

    private final boolean logToken;

    public LogEmailSender(@Value("${khadamat.auth.log-reset-token:false}") boolean logToken) {
        this.logToken = logToken;
    }

    @Override
    public void sendPasswordReset(String toEmail, String rawToken) {
        if (logToken) {
            // Profil dev uniquement : permet de tester sans serveur SMTP.
            log.info("[DEV] Jeton de réinitialisation pour {} : {}", toEmail, rawToken);
        } else {
            log.info("Demande de réinitialisation enregistrée (envoi d'email non configuré).");
        }
    }
}
