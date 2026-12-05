/*
 * Projet : KHADAMAT
 * Fichier : BookingExpiryJob.java
 * Description : Tache planifiee : annule les demandes restees sans reponse
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "khadamat.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class BookingExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(BookingExpiryJob.class);

    private final BookingService bookingService;

    public BookingExpiryJob(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${khadamat.jobs.expiry-delay-ms:600000}", initialDelay = 60000)
    public void expireStaleRequests() {
        int count = bookingService.expireStale();
        if (count > 0) {
            log.info("{} demande(s) expirée(s)", count);
        }
    }
}
