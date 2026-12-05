/*
 * Projet : KHADAMAT
 * Fichier : CategoryRepository.java
 * Description : Acces base de donnees pour les categories
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.khadamat.api.modules.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Integer> {

    List<Category> findByActiveTrueOrderByNameFrAsc();
}
