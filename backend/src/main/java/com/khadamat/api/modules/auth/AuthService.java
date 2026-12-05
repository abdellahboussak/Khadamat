/*
 * Projet : KHADAMAT
 * Fichier : AuthService.java
 * Description : Regles metier de l'authentification : inscription, connexion, refresh, mot de passe
 * Responsable(s) :
 * - BOUSSAK Abdellah
 */
package com.khadamat.api.modules.auth;

import com.khadamat.api.common.BusinessException;
import com.khadamat.api.modules.auth.dto.ChangePasswordRequest;
import com.khadamat.api.modules.auth.dto.LoginRequest;
import com.khadamat.api.modules.auth.dto.RegisterRequest;
import com.khadamat.api.modules.auth.dto.TokenResponse;
import com.khadamat.api.modules.professional.Professional;
import com.khadamat.api.modules.professional.ProfessionalRepository;
import com.khadamat.api.modules.user.PhoneUtil;
import com.khadamat.api.modules.user.Role;
import com.khadamat.api.modules.user.User;
import com.khadamat.api.modules.user.UserRepository;
import com.khadamat.api.modules.user.UserResponse;
import com.khadamat.api.modules.user.UserStatus;
import com.khadamat.api.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ProfessionalRepository professionalRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailSender emailSender;
    private final int maxFailedAttempts;
    private final int lockMinutes;
    private final int refreshTtlDays;
    private final int resetTokenMinutes;

    /** Hash factice : permet de depenser le meme temps de calcul quand l'email n'existe pas. */
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       ProfessionalRepository professionalRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordResetTokenRepository resetTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       EmailSender emailSender,
                       @Value("${khadamat.auth.max-failed-attempts}") int maxFailedAttempts,
                       @Value("${khadamat.auth.lock-minutes}") int lockMinutes,
                       @Value("${khadamat.jwt.refresh-ttl-days}") int refreshTtlDays,
                       @Value("${khadamat.auth.reset-token-minutes}") int resetTokenMinutes) {
        this.userRepository = userRepository;
        this.professionalRepository = professionalRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailSender = emailSender;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockMinutes = lockMinutes;
        this.refreshTtlDays = refreshTtlDays;
        this.resetTokenMinutes = resetTokenMinutes;
        this.dummyHash = passwordEncoder.encode("mot-de-passe-factice-1");
    }

    // ------------------------------------------------------------------ inscription

    @Transactional
    public UserResponse register(RegisterRequest req) {
        if (req.role() == Role.ADMIN) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ROLE",
                    "Ce type de compte ne peut pas être créé.");
        }
        if (!PasswordPolicy.isValid(req.password())) {
            throw weakPassword();
        }
        String email = normalizeEmail(req.email());
        String phone = PhoneUtil.normalize(req.phone());
        String city = req.city() == null ? "" : req.city().trim();
        if (req.role() == Role.PROFESSIONAL && city.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CITY_REQUIRED",
                    "La ville est obligatoire pour un professionnel.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED",
                    "Cette adresse email est déjà utilisée.");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new BusinessException(HttpStatus.CONFLICT, "PHONE_ALREADY_USED",
                    "Ce numéro de téléphone est déjà utilisé.");
        }

        User user = new User(req.role(), req.firstName().trim(), req.lastName().trim(),
                email, phone, passwordEncoder.encode(req.password()));
        try {
            user = userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            // Deux inscriptions simultanees : l'index UNIQUE de MySQL est le dernier garde-fou.
            throw new BusinessException(HttpStatus.CONFLICT, "ACCOUNT_ALREADY_EXISTS",
                    "Un compte existe déjà avec ces informations.");
        }

        if (req.role() == Role.PROFESSIONAL) {
            String businessName = (req.businessName() == null || req.businessName().isBlank())
                    ? user.getFirstName() + " " + user.getLastName()
                    : req.businessName().trim();
            professionalRepository.save(new Professional(user.getId(), businessName, city));
        }
        return UserResponse.from(user);
    }

    // ------------------------------------------------------------------ connexion

    /**
     * noRollbackFor : le compteur d'echecs doit etre enregistre meme quand on lance
     * l'exception 401 (sinon la transaction annulerait l'increment).
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public TokenResponse login(LoginRequest req) {
        String email = normalizeEmail(req.email());
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            passwordEncoder.matches(req.password(), dummyHash);
            throw invalidCredentials();
        }

        LocalDateTime now = LocalDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "ACCOUNT_LOCKED",
                    "Trop de tentatives. Réessayez dans quelques minutes.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            if (attempts >= maxFailedAttempts) {
                user.setLockedUntil(now.plusMinutes(lockMinutes));
                attempts = 0;
            }
            user.setFailedLoginAttempts(attempts);
            userRepository.save(user);
            throw invalidCredentials();
        }

        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED",
                    "Ce compte est suspendu. Contactez le support.");
        }
        if (user.getStatus() == UserStatus.DELETED) {
            throw invalidCredentials();
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        return issueTokens(user);
    }

    // ------------------------------------------------------------------ refresh / logout

    /**
     * Rotation : chaque refresh token n'est utilisable qu'une fois. Si un jeton deja utilise
     * est presente de nouveau (vol probable), toutes les sessions de l'utilisateur sont revoquees.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(TokenUtil.sha256Hex(rawRefreshToken))
                .orElseThrow(this::invalidRefreshToken);

        if (stored.isRevoked()) {
            refreshTokenRepository.revokeAllForUser(stored.getUserId());
            throw invalidRefreshToken();
        }
        if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw invalidRefreshToken();
        }
        User user = userRepository.findById(stored.getUserId())
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(this::invalidRefreshToken);

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueTokens(user);
    }

    /** Toujours silencieux : ne revele pas si le jeton existait. */
    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenRepository.findByTokenHash(TokenUtil.sha256Hex(rawRefreshToken))
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }

    // ------------------------------------------------------------------ mots de passe

    /** Reponse identique que l'email existe ou non (pas d'enumeration de comptes). */
    @Transactional
    public void forgotPassword(String rawEmail) {
        userRepository.findByEmail(normalizeEmail(rawEmail))
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .ifPresent(user -> {
                    LocalDateTime now = LocalDateTime.now();
                    resetTokenRepository.invalidateAllForUser(user.getId(), now);
                    String rawToken = TokenUtil.newRandomToken();
                    resetTokenRepository.save(new PasswordResetToken(user.getId(),
                            TokenUtil.sha256Hex(rawToken), now.plusMinutes(resetTokenMinutes)));
                    emailSender.sendPasswordReset(user.getEmail(), rawToken);
                });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (!PasswordPolicy.isValid(newPassword)) {
            throw weakPassword();
        }
        LocalDateTime now = LocalDateTime.now();
        PasswordResetToken token = resetTokenRepository.findByTokenHash(TokenUtil.sha256Hex(rawToken))
                .filter(t -> t.getUsedAt() == null && t.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN",
                        "Ce lien de réinitialisation est invalide ou expiré."));

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN",
                        "Ce lien de réinitialisation est invalide ou expiré."));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        token.setUsedAt(now);
        resetTokenRepository.save(token);
        refreshTokenRepository.revokeAllForUser(user.getId());
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
                        "Utilisateur introuvable."));
        if (!passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_OLD_PASSWORD",
                    "L'ancien mot de passe est incorrect.");
        }
        if (!PasswordPolicy.isValid(req.newPassword())) {
            throw weakPassword();
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(userId);
    }

    // ------------------------------------------------------------------ utilitaires

    private TokenResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getRole());
        String rawRefresh = TokenUtil.newRandomToken();
        refreshTokenRepository.save(new RefreshToken(user.getId(), TokenUtil.sha256Hex(rawRefresh),
                LocalDateTime.now().plusDays(refreshTtlDays)));
        return new TokenResponse(accessToken, rawRefresh, "Bearer",
                jwtService.accessTtlSeconds(), UserResponse.from(user));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private BusinessException invalidCredentials() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Email ou mot de passe incorrect.");
    }

    private BusinessException invalidRefreshToken() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                "Session expirée. Veuillez vous reconnecter.");
    }

    private BusinessException weakPassword() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD",
                "Le mot de passe doit contenir 8 caractères minimum, avec au moins une lettre et un chiffre.");
    }
}
