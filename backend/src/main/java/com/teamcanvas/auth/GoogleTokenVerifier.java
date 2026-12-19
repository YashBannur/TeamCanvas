package com.teamcanvas.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.teamcanvas.common.exception.UnauthorizedException;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Verifies Google ID-token signature, issuer, expiry, and the configured OAuth client audience. */
@Component
public class GoogleTokenVerifier {

    private final GoogleIdTokenVerifier verifier;
    private final boolean configured;

    public GoogleTokenVerifier(@Value("${app.google.client-id:}") String clientId)
            throws GeneralSecurityException, IOException {
        configured = clientId != null && !clientId.isBlank();
        verifier = new GoogleIdTokenVerifier.Builder(
                GoogleNetHttpTransport.newTrustedTransport(), GsonFactory.getDefaultInstance())
                .setAudience(configured ? List.of(clientId.trim()) : List.of("google-login-not-configured"))
                .build();
    }

    public GoogleIdentity verify(String credential) {
        if (!configured || credential == null || credential.isBlank()) {
            throw new UnauthorizedException("Google sign-in is not configured");
        }
        try {
            GoogleIdToken token = verifier.verify(credential);
            if (token == null) {
                throw new UnauthorizedException("Google credential is invalid or expired");
            }
            GoogleIdToken.Payload payload = token.getPayload();
            if (!Boolean.TRUE.equals(payload.getEmailVerified())
                    || payload.getSubject() == null || payload.getEmail() == null) {
                throw new UnauthorizedException("A verified Google email is required");
            }
            return new GoogleIdentity(payload.getSubject(), payload.getEmail(),
                    (String) payload.get("name"));
        } catch (GeneralSecurityException | IOException ex) {
            throw new UnauthorizedException("Could not verify Google credential");
        }
    }

    public record GoogleIdentity(String subject, String email, String name) { }
}
