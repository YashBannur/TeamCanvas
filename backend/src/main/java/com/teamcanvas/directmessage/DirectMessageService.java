package com.teamcanvas.directmessage;

import com.teamcanvas.directmessage.dto.DirectConversationResponse;
import com.teamcanvas.directmessage.dto.DirectMessageContactResponse;
import com.teamcanvas.directmessage.dto.DirectMessageResponse;
import com.teamcanvas.user.User;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DirectMessageService {

    private final DirectConversationRepository conversationRepository;
    private final DirectMessageRepository messageRepository;
    private final EntityManager entityManager;
    private final SimpMessagingTemplate messagingTemplate;
    private final PresenceService presenceService;

    public DirectMessageService(
            DirectConversationRepository conversationRepository,
            DirectMessageRepository messageRepository,
            EntityManager entityManager,
            SimpMessagingTemplate messagingTemplate,
            PresenceService presenceService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.entityManager = entityManager;
        this.messagingTemplate = messagingTemplate;
        this.presenceService = presenceService;
    }

    @Transactional(readOnly = true)
    public List<DirectMessageContactResponse> contacts(Long userId) {
        return conversationRepository.findContacts(userId).stream()
                .map(contact -> new DirectMessageContactResponse(contact.userId(), contact.name(),
                        contact.email(), presenceService.isOnline(contact.userId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DirectConversationResponse> conversations(Long userId) {
        return conversationRepository.findAllForUser(userId).stream()
                .map(conversation -> toConversationResponse(conversation, userId))
                .toList();
    }

    @Transactional
    public DirectConversationResponse startOrGet(Long userId, Long otherUserId) {
        if (userId.equals(otherUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "You cannot start a conversation with yourself");
        }

        if (conversationRepository.countSharedWorkspaces(userId, otherUserId) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You can only message someone in your workspace");
        }

        long lowId = Math.min(userId, otherUserId);
        long highId = Math.max(userId, otherUserId);

        DirectConversation conversation = conversationRepository
                .findByUserLow_IdAndUserHigh_Id(lowId, highId)
                .orElseGet(() -> conversationRepository.saveAndFlush(
                        new DirectConversation(
                                entityManager.getReference(User.class, lowId),
                                entityManager.getReference(User.class, highId))));

        return conversationRepository.findDetailedById(conversation.getId())
                .map(found -> toConversationResponse(found, userId))
                .orElseThrow();
    }

    @Transactional(readOnly = true)
    public List<DirectMessageResponse> messages(
            Long userId, Long conversationId, int requestedLimit) {
        requireParticipant(userId, conversationId);

        int limit = Math.max(1, Math.min(requestedLimit, 100));
        List<DirectMessage> latest = messageRepository.findLatest(
                conversationId, PageRequest.of(0, limit));

        List<DirectMessage> chronological = new ArrayList<>(latest);
        Collections.reverse(chronological);

        return chronological.stream().map(this::toMessageResponse).toList();
    }

    @Transactional
    public void markDelivered(Long userId, Long conversationId, Long messageId) {
        requireParticipant(userId, conversationId);
        DirectMessage message = messageRepository.findMessage(conversationId, messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
        if (message.getSender().getId().equals(userId)) return;
        message.markDelivered(java.time.Instant.now());
        publishReceipt(message);
    }

    @Transactional
    public void markConversationRead(Long userId, Long conversationId) {
        requireParticipant(userId, conversationId);
        java.time.Instant now = java.time.Instant.now();
        for (DirectMessage message : messageRepository.findUnreadForRecipient(conversationId, userId)) {
            message.markRead(now);
            publishReceipt(message);
        }
    }

    @Transactional
    public DirectMessageResponse send(
            Long userId, Long conversationId, String content) {
        requireParticipant(userId, conversationId);

        DirectConversation conversation = conversationRepository
                .findDetailedById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Conversation not found"));

        DirectMessage message = messageRepository.saveAndFlush(
                new DirectMessage(
                        conversation,
                        entityManager.getReference(User.class, userId),
                        content.trim()));

        conversation.setLastMessageAt(message.getCreatedAt());

        DirectMessageResponse response = toMessageResponse(message);

        // Deliver through each participant's private queue. Clients do not publish messages
        // through STOMP; REST persists them before this event is sent.
        messagingTemplate.convertAndSendToUser(
                conversation.getUserLow().getEmail(),
                "/queue/direct-messages",
                response);
        messagingTemplate.convertAndSendToUser(
                conversation.getUserHigh().getEmail(),
                "/queue/direct-messages",
                response);

        return response;
    }

    private void requireParticipant(Long userId, Long conversationId) {
        if (conversationRepository.countParticipation(conversationId, userId) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You are not part of this conversation");
        }
    }

    private DirectConversationResponse toConversationResponse(
            DirectConversation conversation, Long userId) {
        User other = conversation.getUserLow().getId().equals(userId)
                ? conversation.getUserHigh()
                : conversation.getUserLow();

        return new DirectConversationResponse(
                conversation.getId(),
                other.getId(),
                other.getName(),
                other.getEmail(),
                conversation.getLastMessageAt(),
                messageRepository.countUnread(conversation.getId(), userId),
                presenceService.isOnline(other.getId()));
    }

    private DirectMessageResponse toMessageResponse(DirectMessage message) {
        return new DirectMessageResponse(
                message.getId(),
                message.getConversation().getId(),
                message.getSender().getId(),
                message.getSender().getName(),
                message.getContent(),
                message.getCreatedAt(),
                message.getDeliveredAt(),
                message.getReadAt());
    }

    private void publishReceipt(DirectMessage message) {
        DirectMessageResponse response = toMessageResponse(message);
        DirectConversation conversation = message.getConversation();
        messagingTemplate.convertAndSendToUser(conversation.getUserLow().getEmail(),
                "/queue/direct-messages", response);
        messagingTemplate.convertAndSendToUser(conversation.getUserHigh().getEmail(),
                "/queue/direct-messages", response);
    }
}
