/*
 * Projet : KHADAMAT
 * Fichier : PageDto.java
 * Description : Reponse paginee generique
 * Responsable(s) :
 * - EL OUALI Ahmed
 */
package com.example.khadamat.data.remote.dto;

import java.util.List;

public class PageDto<T> {
    public List<T> content;
    public int page;
    public int size;
    public long totalElements;
    public int totalPages;
}
