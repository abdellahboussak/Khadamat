/*
 * Projet : KHADAMAT
 * Fichier : JwtServiceTest.java
 * Description : Tests unitaires du service JWT (signature, expiration, falsification)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.security;

import com.khadamat.api.modules.user.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";

    @Test
    void generatedTokenCanBeParsed() {
        JwtService service = new JwtService(SECRET, 30);
        String token = service.generateAccessToken(42L, Role.CLIENT);
        Claims claims = service.parse(token);
        assertEquals("42", claims.getSubject());
        assertEquals("CLIENT", claims.get("role", String.class));
        assertEquals(1800, service.accessTtlSeconds());
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService service = new JwtService(SECRET, 30);
        String token = service.generateAccessToken(42L, Role.CLIENT);
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");
        assertThrows(JwtException.class, () -> service.parse(tampered));
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService other = new JwtService("another-secret-another-secret-123456", 30);
        String token = other.generateAccessToken(1L, Role.ADMIN);
        assertThrows(JwtException.class, () -> new JwtService(SECRET, 30).parse(token));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService service = new JwtService(SECRET, -1);
        String token = service.generateAccessToken(1L, Role.CLIENT);
        assertThrows(ExpiredJwtException.class, () -> service.parse(token));
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 30));
    }
}
