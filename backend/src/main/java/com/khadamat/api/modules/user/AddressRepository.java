/*
 * Projet : KHADAMAT
 * Fichier : AddressRepository.java
 * Description : Acces base de donnees pour les adresses
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.user;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Long> {
}
