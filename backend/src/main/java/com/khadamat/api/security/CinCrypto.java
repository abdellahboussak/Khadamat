/*
 * Projet : KHADAMAT
 * Fichier : CinCrypto.java
 * Description : Chiffrement AES-GCM de la CIN avant stockage (la cle vient d'une variable d'environnement)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Format stocke : Base64( IV 12 octets || texte chiffre + tag GCM ). Un IV aleatoire est genere a chaque
 * chiffrement : deux CIN identiques donnent deux valeurs differentes. GCM detecte aussi toute modification.
 */
@Component
public class CinCrypto {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKey key;

    public CinCrypto(@Value("${khadamat.security.cin-key}") String passphrase) {
        if (passphrase == null || passphrase.length() < 16) {
            throw new IllegalStateException("CIN_ENCRYPTION_KEY doit contenir au moins 16 caractères.");
        }
        try {
            // La phrase secrete est transformee en cle AES-256 (SHA-256).
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(passphrase.getBytes(StandardCharsets.UTF_8));
            this.key = new SecretKeySpec(hash, "AES");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }

    public String encrypt(String plain) {
        return Base64.getEncoder().encodeToString(encryptBytes(plain.getBytes(StandardCharsets.UTF_8)));
    }

    /** Meme format que encrypt, mais en octets bruts (photos) : IV 12 octets || chiffre + tag GCM. */
    public byte[] encryptBytes(byte[] plain) {
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plain);
            return ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Chiffrement impossible", e);
        }
    }

    public String decrypt(String stored) {
        try {
            return new String(decryptBytes(Base64.getDecoder().decode(stored)), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Dechiffrement impossible", e);
        }
    }

    public byte[] decryptBytes(byte[] all) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, all, 0, IV_BYTES));
            return cipher.doFinal(all, IV_BYTES, all.length - IV_BYTES);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Dechiffrement impossible", e);
        }
    }
}
