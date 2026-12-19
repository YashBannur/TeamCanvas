package com.teamcanvas.auth;

import com.teamcanvas.auth.dto.AuthResponse;
import com.teamcanvas.auth.dto.ForgotPasswordRequest;
import com.teamcanvas.auth.dto.LoginRequest;
import com.teamcanvas.auth.dto.RegisterRequest;
import com.teamcanvas.auth.dto.ResetPasswordRequest;
import com.teamcanvas.auth.dto.RequestLoginCodeRequest;
import com.teamcanvas.auth.dto.VerifyLoginCodeRequest;
import com.teamcanvas.auth.dto.GoogleLoginRequest;
import com.teamcanvas.user.dto.UserResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

/** Thin controller: validates input, delegates to AuthService, and handles the cookie. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshCookieFactory cookieFactory;

    public AuthController(AuthService authService, RefreshCookieFactory cookieFactory) {
        this.authService = authService;
        this.cookieFactory = cookieFactory;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return withRefreshCookie(authService.login(request));
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        return withRefreshCookie(authService.loginWithGoogle(request.credential()));
    }

    @PostMapping("/login-code/request")
    public ResponseEntity<Void> requestLoginCode(@Valid @RequestBody RequestLoginCodeRequest request) {
        authService.requestLoginCode(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/login-code/verify")
    public ResponseEntity<AuthResponse> verifyLoginCode(@Valid @RequestBody VerifyLoginCodeRequest request) {
        return withRefreshCookie(authService.verifyLoginCode(request.email(), request.code()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.requestPasswordReset(request.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest request) {
        return withRefreshCookie(authService.refresh(readRefreshCookie(request)));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        authService.logout(readRefreshCookie(request));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.clear().toString())
                .build();
    }

    private ResponseEntity<AuthResponse> withRefreshCookie(AuthResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.create(result.refreshToken()).toString())
                .body(result.response());
    }

    private String readRefreshCookie(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, cookieFactory.cookieName());
        return cookie == null ? null : cookie.getValue();
    }
}
