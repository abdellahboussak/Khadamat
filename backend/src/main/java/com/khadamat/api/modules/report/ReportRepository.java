/*
 * Projet : KHADAMAT
 * Fichier : ReportRepository.java
 * Description : Acces base de donnees pour les signalements
 * Responsable(s) :
 * - BOUSSAK Abderrahman
 */
package com.khadamat.api.modules.report;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {

    Page<Report> findByStatus(Report.Status status, Pageable pageable);
}
