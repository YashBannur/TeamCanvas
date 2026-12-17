package com.teamcanvas.auth;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** Sends transactional email through Brevo's HTTPS API (works on Render's free plan). */
@Service
public class BrevoEmailService {

    private static final String SEND_EMAIL_URL = "https://api.brevo.com/v3/smtp/email";

    private final RestClient restClient;
    private final String apiKey;
    private final String fromEmail;
    private final String fromName;

    public BrevoEmailService(
            RestClient.Builder restClientBuilder,
            @Value("${app.brevo.api-key:}") String apiKey,
            @Value("${app.brevo.from-email:no-reply@teamcanvas.app}") String fromEmail,
            @Value("${app.brevo.from-name:TeamCanvas}") String fromName) {
        this.restClient = restClientBuilder.build();
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
        this.fromName = fromName;
    }

    public void sendPasswordReset(String recipient, String resetLink, long expiryMinutes) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("BREVO_API_KEY is not configured");
        }

        String text = "We received a request to reset your TeamCanvas password.\n\n"
                + "Use this link within " + expiryMinutes + " minutes:\n" + resetLink + "\n\n"
                + "If you did not request this, you can ignore this email.";
        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", fromName, "email", fromEmail),
                "to", List.of(Map.of("email", recipient)),
                "subject", "Reset your TeamCanvas password",
                "textContent", text);

        restClient.post()
                .uri(SEND_EMAIL_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .header("api-key", apiKey)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    public void sendLoginCode(String recipient, String name, String code, long expiryMinutes) {
        sendText(recipient, "Your TeamCanvas login code", "Hi " + name + ",\n\n"
                + "Your TeamCanvas login code is " + code + ". It expires in " + expiryMinutes
                + " minutes and can only be used once. If you did not request it, you can ignore this email.");
    }

    public void sendWelcome(String recipient, String name) {
        sendText(recipient, "Welcome to TeamCanvas", "Hi " + name + ",\n\n"
                + "Your TeamCanvas account is ready. Sign in to organize your projects, tasks, and team conversations.\n\n"
                + "TeamCanvas");
    }

    public void sendWorkspaceInvitation(String recipient, String inviteeName, String inviterName,
                                        String workspaceName, String role, String invitationLink) {
        sendText(recipient, "You're invited to " + workspaceName + " on TeamCanvas",
                "Hi " + inviteeName + ",\n\n" + inviterName + " invited you to join the workspace \""
                        + workspaceName + "\" as a " + role + ".\n\n"
                        + "Sign in to review your invitation: " + invitationLink + "\n\n"
                        + "Invitations expire after 7 days.");
    }

    private void sendText(String recipient, String subject, String text) {
        if (apiKey.isBlank()) throw new IllegalStateException("BREVO_API_KEY is not configured");
        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", fromName, "email", fromEmail),
                "to", List.of(Map.of("email", recipient)),
                "subject", subject,
                "textContent", text);
        restClient.post().uri(SEND_EMAIL_URL).contentType(MediaType.APPLICATION_JSON)
                .header("api-key", apiKey).body(payload).retrieve().toBodilessEntity();
    }
}
