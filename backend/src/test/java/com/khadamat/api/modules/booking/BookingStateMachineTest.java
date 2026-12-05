/*
 * Projet : KHADAMAT
 * Fichier : BookingStateMachineTest.java
 * Description : Tests exhaustifs de la machine a etats des reservations
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import com.khadamat.api.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingStateMachineTest {

    private static String key(BookingStatus from, BookingStatus to, BookingActor actor) {
        return from + ">" + to + ">" + actor;
    }

    /** La liste COMPLETE des transitions autorisees. Tout le reste doit etre refuse. */
    private static final Set<String> ALLOWED = Set.of(
            key(BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingActor.PROFESSIONAL),
            key(BookingStatus.PENDING, BookingStatus.REJECTED, BookingActor.PROFESSIONAL),
            key(BookingStatus.PENDING, BookingStatus.CANCELLED, BookingActor.CLIENT),
            key(BookingStatus.PENDING, BookingStatus.CANCELLED, BookingActor.SYSTEM),
            key(BookingStatus.ACCEPTED, BookingStatus.IN_PROGRESS, BookingActor.PROFESSIONAL),
            key(BookingStatus.ACCEPTED, BookingStatus.CANCELLED, BookingActor.CLIENT),
            key(BookingStatus.ACCEPTED, BookingStatus.CANCELLED, BookingActor.PROFESSIONAL),
            key(BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED, BookingActor.PROFESSIONAL));

    @Test
    void everyCombinationMatchesTheAllowedList() {
        Set<String> actuallyAllowed = new HashSet<>();
        for (BookingStatus from : BookingStatus.values()) {
            for (BookingStatus to : BookingStatus.values()) {
                for (BookingActor actor : BookingActor.values()) {
                    if (BookingStateMachine.isAllowed(from, to, actor)) {
                        actuallyAllowed.add(key(from, to, actor));
                    }
                }
            }
        }
        assertEquals(ALLOWED, actuallyAllowed);
    }

    @Test
    void clientCannotCompleteABookingThatWasNeverAccepted() {
        assertEquals(false, BookingStateMachine.isAllowed(BookingStatus.PENDING, BookingStatus.COMPLETED, BookingActor.CLIENT));
        assertEquals(false, BookingStateMachine.isAllowed(BookingStatus.PENDING, BookingStatus.COMPLETED, BookingActor.PROFESSIONAL));
    }

    @Test
    void finalStatusesHaveNoWayOut() {
        for (BookingStatus finalStatus : new BookingStatus[]{BookingStatus.REJECTED, BookingStatus.CANCELLED,
                BookingStatus.COMPLETED}) {
            for (BookingStatus to : BookingStatus.values()) {
                for (BookingActor actor : BookingActor.values()) {
                    assertEquals(false, BookingStateMachine.isAllowed(finalStatus, to, actor));
                }
            }
        }
    }

    @Test
    void requireThrowsConflictWithStableCode() {
        BusinessException ex = assertThrows(BusinessException.class, () -> BookingStateMachine.require(
                BookingStatus.COMPLETED, BookingStatus.CANCELLED, BookingActor.CLIENT));
        assertEquals("INVALID_STATUS_TRANSITION", ex.getCode());
        assertEquals(409, ex.getStatus().value());
        assertDoesNotThrow(() -> BookingStateMachine.require(
                BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingActor.PROFESSIONAL));
    }
}
