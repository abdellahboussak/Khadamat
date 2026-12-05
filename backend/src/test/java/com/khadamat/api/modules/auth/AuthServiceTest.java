/*
 * Projet : KHADAMAT
 * Fichier : AuthServiceTest.java
 * Description : Tests unitaires des regles d'authentification (Mockito, sans base de donnees)
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.auth.dto.LoginRequest;
import com.khadamat.api.modules.auth.dto.RegisterRequest;
import com.khadamat.api.modules.auth.dto.TokenResponse;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.user.Role;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import com.khadamat.api.modules.user.UserResponse;
import com.khadamat.api.modules.user.UserStatus;
import com.khadamat.api.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final String PASSWORD = "Motdepasse1";

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProfessionalRepository professionalRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordResetTokenRepository resetTokenRepository;
    @Mock
    private EmailSender emailSender;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // 4 = rapide pour les tests
    private final JwtService jwtService = new JwtService("unit-test-secret-unit-test-secret-1234", 30);
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(userRepository, professionalRepository, refreshTokenRepository,
                resetTokenRepository, encoder, jwtService, emailSender, 5, 15, 7, 30);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                ReflectionTestUtils.setField(u, "id", 1L);
            }
            return u;
        });
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ------------------------------------------------------------ inscription

    @Test
    void registerRejectsAdminRole() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(request(Role.ADMIN, "a@example.com", "0661234567", PASSWORD, null)));
        assertEquals("INVALID_ROLE", ex.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void registerRejectsWeakPassword() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(request(Role.CLIENT, "a@example.com", "0661234567", "abcdefgh", null)));
        assertEquals("WEAK_PASSWORD", ex.getCode());
    }

    @Test
    void registerProfessionalRequiresCity() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(request(Role.PROFESSIONAL, "p@example.com", "0661234567", PASSWORD, " ")));
        assertEquals("CITY_REQUIRED", ex.getCode());
    }

    @Test
    void registerRejectsDuplicateEmailEvenWithDifferentCase() {
        when(userRepository.existsByEmail("salma@example.com")).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(request(Role.CLIENT, "Salma@Example.com", "0661234567", PASSWORD, null)));
        assertEquals("EMAIL_ALREADY_USED", ex.getCode());
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void registerRejectsDuplicatePhone() {
        when(userRepository.existsByPhone("0661234567")).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(request(Role.CLIENT, "x@example.com", "+212661234567", PASSWORD, null)));
        assertEquals("PHONE_ALREADY_USED", ex.getCode());
    }

    @Test
    void registerClientNormalizesDataAndHashesPassword() {
        UserResponse response = service.register(
                request(Role.CLIENT, "Salma@Example.com", "+212661234567", PASSWORD, null));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("salma@example.com", saved.getEmail());
        assertEquals("0661234567", saved.getPhone());
        assertTrue(saved.getPasswordHash().startsWith("$2"));
        assertFalse(saved.getPasswordHash().contains(PASSWORD));
        assertEquals(Role.CLIENT, response.role());
        verify(professionalRepository, never()).save(any(Professional.class));
    }

    @Test
    void registerProfessionalCreatesProfileWithDefaultBusinessName() {
        service.register(request(Role.PROFESSIONAL, "p@example.com", "0661234567", PASSWORD, "Casablanca"));

        ArgumentCaptor<Professional> captor = ArgumentCaptor.forClass(Professional.class);
        verify(professionalRepository).save(captor.capture());
        assertEquals("Salma Bennani", captor.getValue().getBusinessName());
        assertEquals("Casablanca", captor.getValue().getCity());
    }

    // ------------------------------------------------------------ connexion

    @Test
    void loginWithUnknownEmailIsUnauthorized() {
        when(userRepository.findByEmail("inconnu@example.com")).thenReturn(Optional.empty());
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.login(new LoginRequest("inconnu@example.com", PASSWORD)));
        assertEquals("INVALID_CREDENTIALS", ex.getCode());
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void wrongPasswordIncrementsFailedAttempts() {
        User user = existingUser();
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.login(new LoginRequest("salma@example.com", "Mauvais123")));
        assertEquals("INVALID_CREDENTIALS", ex.getCode());
        assertEquals(1, user.getFailedLoginAttempts());
    }

    @Test
    void fifthFailureLocksAccountAndSixthAttemptIsTooManyRequests() {
        User user = existingUser();
        for (int i = 0; i < 5; i++) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> service.login(new LoginRequest("salma@example.com", "Mauvais123")));
            assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        }
        assertNotNull(user.getLockedUntil());
        assertTrue(user.getLockedUntil().isAfter(LocalDateTime.now()));

        // Meme avec le bon mot de passe, le compte reste verrouille.
        BusinessException locked = assertThrows(BusinessException.class,
                () -> service.login(new LoginRequest("salma@example.com", PASSWORD)));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, locked.getStatus());
        assertEquals("ACCOUNT_LOCKED", locked.getCode());
    }

    @Test
    void successfulLoginResetsCountersAndReturnsTokens() {
        User user = existingUser();
        user.setFailedLoginAttempts(3);

        TokenResponse response = service.login(new LoginRequest(" Salma@Example.com ", PASSWORD));

        assertEquals(0, user.getFailedLoginAttempts());
        assertEquals("Bearer", response.tokenType());
        assertEquals("1", jwtService.parse(response.accessToken()).getSubject());
        assertFalse(response.refreshToken().isBlank());
        assertEquals(1800, response.expiresInSeconds());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void suspendedAccountCannotLogIn() {
        User user = existingUser();
        user.setStatus(UserStatus.SUSPENDED);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.login(new LoginRequest("salma@example.com", PASSWORD)));
        assertEquals("ACCOUNT_SUSPENDED", ex.getCode());
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    // ------------------------------------------------------------ refresh / mots de passe

    @Test
    void refreshRotatesTheToken() {
        User user = existingUser();
        RefreshToken stored = new RefreshToken(1L, TokenUtil.sha256Hex("raw-refresh"), LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHash(TokenUtil.sha256Hex("raw-refresh"))).thenReturn(Optional.of(stored));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        TokenResponse response = service.refresh("raw-refresh");

        assertTrue(stored.isRevoked());
        assertNotNull(response.accessToken());
    }

    @Test
    void reusedRefreshTokenRevokesAllSessions() {
        RefreshToken stolen = new RefreshToken(1L, TokenUtil.sha256Hex("raw-refresh"), LocalDateTime.now().plusDays(1));
        stolen.setRevoked(true);
        when(refreshTokenRepository.findByTokenHash(TokenUtil.sha256Hex("raw-refresh"))).thenReturn(Optional.of(stolen));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.refresh("raw-refresh"));

        assertEquals("INVALID_REFRESH_TOKEN", ex.getCode());
        verify(refreshTokenRepository).revokeAllForUser(1L);
    }

    @Test
    void expiredRefreshTokenIsRejected() {
        RefreshToken old = new RefreshToken(1L, TokenUtil.sha256Hex("raw-refresh"), LocalDateTime.now().minusMinutes(1));
        when(refreshTokenRepository.findByTokenHash(TokenUtil.sha256Hex("raw-refresh"))).thenReturn(Optional.of(old));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.refresh("raw-refresh"));
        assertEquals("INVALID_REFRESH_TOKEN", ex.getCode());
    }

    @Test
    void forgotPasswordForUnknownEmailSendsNothingAndDoesNotFail() {
        when(userRepository.findByEmail("inconnu@example.com")).thenReturn(Optional.empty());
        service.forgotPassword("inconnu@example.com");
        verify(emailSender, never()).sendPasswordReset(any(), any());
    }

    @Test
    void forgotPasswordForKnownEmailStoresHashedTokenAndSendsRawToken() {
        existingUser();
        service.forgotPassword("salma@example.com");

        ArgumentCaptor<PasswordResetToken> stored = ArgumentCaptor.forClass(PasswordResetToken.class);
        ArgumentCaptor<String> raw = ArgumentCaptor.forClass(String.class);
        verify(resetTokenRepository).save(stored.capture());
        verify(emailSender).sendPasswordReset(any(), raw.capture());
        assertFalse(raw.getValue().isBlank());
        assertTrue(stored.getValue().getExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void resetPasswordRejectsExpiredToken() {
        PasswordResetToken expired = new PasswordResetToken(1L, TokenUtil.sha256Hex("tok"), LocalDateTime.now().minusMinutes(1));
        when(resetTokenRepository.findByTokenHash(TokenUtil.sha256Hex("tok"))).thenReturn(Optional.of(expired));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.resetPassword("tok", "Nouveau1234"));
        assertEquals("INVALID_RESET_TOKEN", ex.getCode());
    }

    @Test
    void resetPasswordRejectsAlreadyUsedToken() {
        PasswordResetToken used = new PasswordResetToken(1L, TokenUtil.sha256Hex("tok"), LocalDateTime.now().plusMinutes(10));
        used.setUsedAt(LocalDateTime.now().minusMinutes(1));
        when(resetTokenRepository.findByTokenHash(TokenUtil.sha256Hex("tok"))).thenReturn(Optional.of(used));
        BusinessException ex = assertThrows(BusinessException.class, () -> service.resetPassword("tok", "Nouveau1234"));
        assertEquals("INVALID_RESET_TOKEN", ex.getCode());
    }

    @Test
    void resetPasswordChangesPasswordAndRevokesSessions() {
        User user = existingUser();
        PasswordResetToken valid = new PasswordResetToken(1L, TokenUtil.sha256Hex("tok"), LocalDateTime.now().plusMinutes(10));
        when(resetTokenRepository.findByTokenHash(TokenUtil.sha256Hex("tok"))).thenReturn(Optional.of(valid));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        service.resetPassword("tok", "Nouveau1234");

        assertTrue(encoder.matches("Nouveau1234", user.getPasswordHash()));
        assertNotNull(valid.getUsedAt());
        verify(refreshTokenRepository).revokeAllForUser(1L);
    }

    // ------------------------------------------------------------ utilitaires de test

    private User existingUser() {
        User user = new User(Role.CLIENT, "Salma", "Bennani", "salma@example.com", "0661234567",
                encoder.encode(PASSWORD));
        ReflectionTestUtils.setField(user, "id", 1L);
        when(userRepository.findByEmail("salma@example.com")).thenReturn(Optional.of(user));
        return user;
    }

    private RegisterRequest request(Role role, String email, String phone, String password, String city) {
        return new RegisterRequest(role, "Salma", "Bennani", email, phone, password, null, city);
    }
}
