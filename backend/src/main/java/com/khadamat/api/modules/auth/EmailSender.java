/*
 * Projet : KHADAMAT
 * Fichier : EmailSender.java
 * Description : Interface d'envoi d'emails (implementation SMTP a ajouter plus tard)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth;

public interface EmailSender {

    void sendPasswordReset(String toEmail, String rawToken);
}
