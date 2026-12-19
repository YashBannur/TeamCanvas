package com.teamcanvas.auth;

import com.teamcanvas.auth.dto.AuthResponse;
import com.teamcanvas.auth.dto.LoginRequest;
import com.teamcanvas.auth.dto.RegisterRequest;
import com.teamcanvas.common.exception.ConflictException;
import com.teamcanvas.common.exception.ResourceNotFoundException;
import com.teamcanvas.common.exception.UnauthorizedException;
import com.teamcanvas.common.util.Emails;
import com.teamcanvas.config.AppProperties;
import com.teamcanvas.security.JwtService;
import com.teamcanvas.security.UserPrincipal;
import com.teamcanvas.user.User;
import com.teamcanvas.user.UserRepository;
import com.teamcanvas.user.dto.UserResponse;
import java.time.Instant;
import java.time.Duration;
import java.util.Locale;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration, login, refresh (with token rotation) and logout.
 *
 * Token model:
 *  - access token: short-lived JWT, sent by the client in the Authorization header.
 *  - refresh token: random opaque value in an HttpOnly cookie; only its hash is stored. Every refresh revokes the
 *    old token and issues a new one with a fresh lifetime (a sliding session).
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final BrevoEmailService emailService;
    private final String frontendUrl;
    private final Duration resetExpiry;
    private final Duration resetResendCooldown;
    private final EmailLoginCodeRepository emailLoginCodeRepository;
    private final GoogleTokenVerifier googleTokenVerifier;
    private final Duration loginCodeExpiry;
    private final Duration loginCodeResendCooldown;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int MAX_LOGIN_CODE_ATTEMPTS = 5;

    @Autowired
    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       AppProperties properties,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       BrevoEmailService emailService,
                       @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
                       @Value("${app.password-reset.expiry:20m}") Duration resetExpiry,
                       @Value("${app.password-reset.resend-cooldown:1m}") Duration resetResendCooldown,
                       EmailLoginCodeRepository emailLoginCodeRepository,
                       GoogleTokenVerifier googleTokenVerifier,
                       @Value("${app.login-code.expiry:5m}") Duration loginCodeExpiry,
                       @Value("${app.login-code.resend-cooldown:1m}") Duration loginCodeResendCooldown) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.properties = properties;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.resetExpiry = resetExpiry;
        this.resetResendCooldown = resetResendCooldown;
        this.emailLoginCodeRepository = emailLoginCodeRepository;
        this.googleTokenVerifier = googleTokenVerifier;
        this.loginCodeExpiry = loginCodeExpiry;
        this.loginCodeResendCooldown = loginCodeResendCooldown;
    }

    /** Retained for existing unit tests and callers that only exercise password authentication. */
    AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                JwtService jwtService, AppProperties properties,
                PasswordResetTokenRepository passwordResetTokenRepository,
                BrevoEmailService emailService, String frontendUrl,
                Duration resetExpiry, Duration resetResendCooldown) {
        this(userRepository, refreshTokenRepository, passwordEncoder, authenticationManager,
                jwtService, properties, passwordResetTokenRepository, emailService, frontendUrl,
                resetExpiry, resetResendCooldown, null, null, Duration.ofMinutes(5), Duration.ofMinutes(1));
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = Emails.normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);
        try {
            emailService.sendWelcome(saved.getEmail(), saved.getName());
        } catch (RuntimeException ex) {
            log.error("Could not send the welcome email through Brevo");
        }
        return UserResponse.from(saved);
    }

    /** Sends a short-lived login code. The response is deliberately identical for known and unknown addresses. */
    @Transactional
    public void requestLoginCode(String suppliedEmail) {
        String email = Emails.normalize(suppliedEmail);
        userRepository.findByEmail(email).ifPresent(user -> {
            Instant now = Instant.now();
            if (emailLoginCodeRepository.existsByUser_IdAndCreatedAtAfter(
                    user.getId(), now.minus(loginCodeResendCooldown))) return;

            emailLoginCodeRepository.deleteByUser_Id(user.getId());
            String code = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
            emailLoginCodeRepository.save(new EmailLoginCode(
                    user, sha256Hex(code), now.plus(loginCodeExpiry)));
            try {
                emailService.sendLoginCode(user.getEmail(), user.getName(), code, loginCodeExpiry.toMinutes());
            } catch (RuntimeException ex) {
                log.error("Could not send a login code through Brevo");
            }
        });
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResult verifyLoginCode(String suppliedEmail, String code) {
        String email = Emails.normalize(suppliedEmail);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("The code is invalid or expired"));
        EmailLoginCode stored = emailLoginCodeRepository
                .findTopByUser_IdAndUsedFalseOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new UnauthorizedException("The code is invalid or expired"));
        if (stored.isExpired(Instant.now()) || stored.getAttempts() >= MAX_LOGIN_CODE_ATTEMPTS) {
            stored.markUsed();
            throw new UnauthorizedException("The code is invalid or expired");
        }
        if (!MessageDigest.isEqual(stored.getCodeHash().getBytes(StandardCharsets.US_ASCII),
                sha256Hex(code).getBytes(StandardCharsets.US_ASCII))) {
            stored.recordFailedAttempt();
            throw new UnauthorizedException("The code is invalid or expired");
        }
        stored.markUsed();
        return issueTokens(user);
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    @Transactional
    public AuthResult login(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(Emails.normalize(request.email()), request.password()));
        } catch (AuthenticationException ex) {
            // Same message for "unknown email" and "wrong password" so attackers cannot discover which emails exist.
            throw new UnauthorizedException("Invalid email or password");
        }
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return issueTokens(user);
    }

    @Transactional
    public AuthResult loginWithGoogle(String credential) {
        GoogleTokenVerifier.GoogleIdentity identity = googleTokenVerifier.verify(credential);
        String email = Emails.normalize(identity.email()).toLowerCase(Locale.ROOT);

        User user = userRepository.findByGoogleSubject(identity.subject()).orElseGet(() -> {
            User existing = userRepository.findByEmail(email).orElse(null);
            if (existing != null) {
                if (existing.getGoogleSubject() != null
                        && !existing.getGoogleSubject().equals(identity.subject())) {
                    throw new ConflictException("This email is linked to a different Google account");
                }
                existing.setGoogleSubject(identity.subject());
                return userRepository.save(existing);
            }

            String displayName = identity.name() == null || identity.name().isBlank()
                    ? email.substring(0, email.indexOf('@')) : identity.name().trim();
            displayName = displayName.substring(0, Math.min(100, displayName.length()));
            String randomPassword = TokenUtil.generateRawToken();
            User created = new User(displayName, email, passwordEncoder.encode(randomPassword));
            created.setGoogleSubject(identity.subject());
            User saved = userRepository.save(created);
            try {
                emailService.sendWelcome(saved.getEmail(), saved.getName());
            } catch (RuntimeException ex) {
                log.error("Could not send the welcome email through Brevo");
            }
            return saved;
        });
        return issueTokens(user);
    }

    /** Always returns the same response from the controller, whether or not the email exists. */
    @Transactional
    public void requestPasswordReset(String suppliedEmail) {
        String email = Emails.normalize(suppliedEmail).toLowerCase(Locale.ROOT);
        userRepository.findByEmail(email).ifPresent(user -> {
            Instant now = Instant.now();
            if (passwordResetTokenRepository.existsByUser_IdAndUsedFalseAndCreatedAtAfter(
                    user.getId(), now.minus(resetResendCooldown))) {
                return;
            }

            passwordResetTokenRepository.deleteByUser_Id(user.getId());
            String rawToken = TokenUtil.generateRawToken();
            passwordResetTokenRepository.save(
                    new PasswordResetToken(user, TokenUtil.sha256Hex(rawToken), now.plus(resetExpiry)));

            String link = frontendUrl + "/reset-password?token=" + rawToken;
            try {
                emailService.sendPasswordReset(user.getEmail(), link, resetExpiry.toMinutes());
            } catch (RuntimeException ex) {
                // Do not reveal whether an account exists or expose mail-provider details to the requester.
                log.error("Could not send a password reset email through Brevo");
            }
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenHash(TokenUtil.sha256Hex(rawToken))
                .filter(token -> !token.isUsed() && !token.isExpired())
                .orElseThrow(() -> new com.teamcanvas.common.exception.BadRequestException(
                        "This password reset link is invalid or has expired"));

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        resetToken.setUsed(true);
        refreshTokenRepository.revokeAllForUser(user.getId());
    }

    @Transactional
    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is missing");
        }
        RefreshToken stored = refreshTokenRepository.findByTokenHash(TokenUtil.sha256Hex(rawRefreshToken))
                .orElseThrow(() -> new UnauthorizedException("Refresh token is invalid"));
        if (stored.isRevoked() || stored.isExpired()) {
            throw new UnauthorizedException("Refresh token is expired or revoked");
        }
        // Rotation: a refresh token can be used exactly once.
        stored.setRevoked(true);
        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(TokenUtil.sha256Hex(rawRefreshToken))
                .ifPresent(token -> token.setRevoked(true));
    }

    private AuthResult issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(UserPrincipal.from(user));

        String rawRefreshToken = TokenUtil.generateRawToken();
        Instant expiresAt = Instant.now().plus(properties.refresh().expiry());
        refreshTokenRepository.save(new RefreshToken(user, TokenUtil.sha256Hex(rawRefreshToken), expiresAt));

        AuthResponse response = new AuthResponse(
                accessToken, "Bearer", jwtService.getAccessTokenExpirySeconds(), UserResponse.from(user));
        return new AuthResult(response, rawRefreshToken);
    }
}
