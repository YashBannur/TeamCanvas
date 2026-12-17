package com.teamcanvas.security;

import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class StompJwtChannelInterceptor implements ChannelInterceptor {

    private static final String PRIVATE_QUEUE = "/user/queue/direct-messages";
    private static final String PRESENCE_QUEUE = "/user/queue/presence";

    private final JwtService jwtService;

    public StompJwtChannelInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) {
            return message;
        }

        if (SimpMessageType.CONNECT.equals(accessor.getMessageType())) {
            String authorization =
                    accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);

            if (authorization == null || !authorization.startsWith("Bearer ")) {
                throw new AccessDeniedException("WebSocket bearer token is required");
            }

            String token = authorization.substring("Bearer ".length()).trim();
            UserPrincipal principal = jwtService.parse(token)
                    .orElseThrow(() -> new AccessDeniedException(
                            "WebSocket bearer token is invalid or expired"));

            accessor.setUser(new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities()));
        }

        if (SimpMessageType.SUBSCRIBE.equals(accessor.getMessageType())) {
            String destination = accessor.getDestination();
            if (accessor.getUser() == null
                    || (!PRIVATE_QUEUE.equals(destination) && !PRESENCE_QUEUE.equals(destination))) {
                throw new AccessDeniedException("Subscription is not allowed");
            }
        }

        // Messages are persisted through the authenticated REST endpoint.
        if (SimpMessageType.MESSAGE.equals(accessor.getMessageType())) {
            throw new AccessDeniedException("Send messages through the REST API");
        }

        return message;
    }
}
