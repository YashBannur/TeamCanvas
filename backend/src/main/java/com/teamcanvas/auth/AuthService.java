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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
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
    private final JavaMailSender mailSender;
    private final String frontendUrl;
    private final String mailFrom;
    private final Duration resetExpiry;
    private final Duration resetResendCooldown;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       AppProperties properties,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       JavaMailSender mailSender,
                       @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
                       @Value("${spring.mail.from:no-reply@teamcanvas.app}") String mailFrom,
                       @Value("${app.password-reset.expiry:20m}") Duration resetExpiry,
                       @Value("${app.password-reset.resend-cooldown:1m}") Duration resetResendCooldown) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.properties = properties;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.mailFrom = mailFrom;
        this.resetExpiry = resetExpiry;
        this.resetResendCooldown = resetResendCooldown;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = Emails.normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()));
        return UserResponse.from(userRepository.save(user));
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
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(user.getEmail());
            message.setSubject("Reset your TeamCanvas password");
            message.setText("We received a request to reset your TeamCanvas password.\n\n"
                    + "Use this link within " + resetExpiry.toMinutes() + " minutes:\n" + link + "\n\n"
                    + "If you did not request this, you can ignore this email.");
            try {
                mailSender.send(message);
            } catch (MailException ex) {
                // Do not reveal whether an account exists or expose mail-provider details to the requester.
                log.error("Could not send a password reset email", ex);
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
