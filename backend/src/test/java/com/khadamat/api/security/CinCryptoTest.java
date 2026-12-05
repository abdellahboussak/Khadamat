/*
 * Projet : KHADAMAT
 * Fichier : CinCryptoTest.java
 * Description : Tests unitaires du chiffrement AES-GCM de la CIN
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.security;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CinCryptoTest {

    private final CinCrypto crypto = new CinCrypto("unit-test-cin-key-123456");

    @Test
    void encryptThenDecryptReturnsTheOriginal() {
        assertEquals("AB123456", crypto.decrypt(crypto.encrypt("AB123456")));
    }

    @Test
    void storedValueDoesNotContainThePlainCin() {
        assertFalse(crypto.encrypt("AB123456").contains("AB123456"));
    }

    @Test
    void sameCinEncryptedTwiceGivesDifferentValues() {
        assertNotEquals(crypto.encrypt("AB123456"), crypto.encrypt("AB123456"));
    }

    @Test
    void tamperedValueIsRejected() {
        byte[] bytes = Base64.getDecoder().decode(crypto.encrypt("AB123456"));
        bytes[bytes.length - 1] ^= 0x01;
        String tampered = Base64.getEncoder().encodeToString(bytes);
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(tampered));
    }

    @Test
    void anotherKeyCannotDecrypt() {
        CinCrypto other = new CinCrypto("another-cin-key-abcdef-123");
        String stored = crypto.encrypt("AB123456");
        assertThrows(IllegalStateException.class, () -> other.decrypt(stored));
    }

    @Test
    void shortKeyIsRefusedAtStartup() {
        assertThrows(IllegalStateException.class, () -> new CinCrypto("short"));
    }
}
