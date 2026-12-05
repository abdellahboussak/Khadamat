/*
 * Projet : KHADAMAT
 * Fichier : BookingStatusHistoryRepository.java
 * Description : Acces base de donnees pour l'historique des statuts
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.booking;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingStatusHistoryRepository extends JpaRepository<BookingStatusHistory, Long> {
}
