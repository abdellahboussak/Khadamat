/*
 * Projet : KHADAMAT
 * Fichier : VerificationDocumentRepository.java
 * Description : Acces aux photos de verification (table verification_documents)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.professional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationDocumentRepository extends JpaRepository<VerificationDocument, Long> {
}
