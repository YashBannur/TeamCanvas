package com.teamcanvas.directmessage;

import com.teamcanvas.security.UserPrincipal;
import java.security.Principal;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/** Ephemeral online state for active authenticated WebSocket sessions. */
@Service
public class PresenceService {
    private final ConcurrentMap<Long, Set<String>> sessionsByUser = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messagingTemplate;
    private final DirectConversationRepository conversationRepository;

    public PresenceService(SimpMessagingTemplate messagingTemplate,
                           DirectConversationRepository conversationRepository) {
        this.messagingTemplate = messagingTemplate;
        this.conversationRepository = conversationRepository;
    }

    public boolean isOnline(Long userId) {
        Set<String> sessions = sessionsByUser.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    @EventListener
    public void onConnected(SessionConnectedEvent event) {
        Long userId = userId(event.getUser());
        String sessionId = StompHeaderAccessor.wrap(event.getMessage()).getSessionId();
        if (userId == null || sessionId == null) return;
        Set<String> sessions = sessionsByUser.computeIfAbsent(userId, ignored -> ConcurrentHashMap.newKeySet());
        if (sessions.add(sessionId) && sessions.size() == 1) {
            notifySharedWorkspaceContacts(userId, true);
        }
        if (sessions.size() == 1 && event.getUser() != null) {
            conversationRepository.findContacts(userId).stream().filter(contact -> isOnline(contact.userId()))
                    .forEach(contact -> messagingTemplate.convertAndSendToUser(
                            event.getUser().getName(), "/queue/presence",
                            new PresenceUpdate(contact.userId(), true)));
        }
    }

    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {
        Long userId = userId(event.getUser());
        if (userId == null) return;
        Set<String> sessions = sessionsByUser.get(userId);
        if (sessions != null && sessions.remove(event.getSessionId()) && sessions.isEmpty()) {
            sessionsByUser.remove(userId, sessions);
            notifySharedWorkspaceContacts(userId, false);
        }
    }

    private void notifySharedWorkspaceContacts(Long userId, boolean online) {
        PresenceUpdate update = new PresenceUpdate(userId, online);
        conversationRepository.findContacts(userId).forEach(contact ->
                messagingTemplate.convertAndSendToUser(
                        contact.email(), "/queue/presence", update));
    }

    private Long userId(Principal principal) {
        if (principal instanceof org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth
                && auth.getPrincipal() instanceof UserPrincipal user) return user.getId();
        if (principal instanceof UserPrincipal user) return user.getId();
        return null;
    }
}
