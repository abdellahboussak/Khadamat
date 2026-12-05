/*
 * Projet : KHADAMAT
 * Fichier : BookingStateMachine.java
 * Description : Machine a etats des reservations : transitions autorisees par auteur
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import com.khadamat.api.common.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Seule source de verite des changements de statut. Tout ce qui n'est pas liste ici est refuse (HTTP 409).
 * <pre>
 * PENDING     -> ACCEPTED (pro), REJECTED (pro), CANCELLED (client ou systeme)
 * ACCEPTED    -> IN_PROGRESS (pro), CANCELLED (client ou pro)
 * IN_PROGRESS -> COMPLETED (pro)
 * </pre>
 */
public final class BookingStateMachine {

    private static final Map<BookingStatus, Map<BookingStatus, Set<BookingActor>>> RULES =
            new EnumMap<>(BookingStatus.class);

    static {
        allow(BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingActor.PROFESSIONAL);
        allow(BookingStatus.PENDING, BookingStatus.REJECTED, BookingActor.PROFESSIONAL);
        allow(BookingStatus.PENDING, BookingStatus.CANCELLED, BookingActor.CLIENT, BookingActor.SYSTEM);
        allow(BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS, BookingActor.PROFESSIONAL);
        allow(BookingStatus.ACCEPTED, BookingStatus.CANCELLED, BookingActor.CLIENT, BookingActor.PROFESSIONAL);
        allow(BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED, BookingActor.PROFESSIONAL);
    }

    private BookingStateMachine() {
    }

    private static void allow(BookingStatus from, BookingStatus to, BookingActor first, BookingActor... others) {
        RULES.computeIfAbsent(from, k -> new EnumMap<>(BookingStatus.class))
                .put(to, EnumSet.of(first, others));
    }

    public static boolean isAllowed(BookingStatus from, BookingStatus to, BookingActor actor) {
        Map<BookingStatus, Set<BookingActor>> targets = RULES.get(from);
        return targets != null && targets.containsKey(to) && targets.get(to).contains(actor);
    }

    public static void require(BookingStatus from, BookingStatus to, BookingActor actor) {
        if (!isAllowed(from, to, actor)) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                    "Cette action n'est pas possible pour une réservation « " + from + " ».");
        }
    }
}
