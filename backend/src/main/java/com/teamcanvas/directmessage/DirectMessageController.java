package com.teamcanvas.directmessage;

import com.teamcanvas.directmessage.dto.DirectConversationResponse;
import com.teamcanvas.directmessage.dto.DirectMessageContactResponse;
import com.teamcanvas.directmessage.dto.DirectMessageResponse;
import com.teamcanvas.directmessage.dto.SendDirectMessageRequest;
import com.teamcanvas.directmessage.dto.StartDirectConversationRequest;
import com.teamcanvas.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/direct-messages")
public class DirectMessageController {

    private final DirectMessageService service;

    public DirectMessageController(DirectMessageService service) {
        this.service = service;
    }

    @GetMapping("/contacts")
    public List<DirectMessageContactResponse> contacts(
            @AuthenticationPrincipal UserPrincipal principal) {
        return service.contacts(principal.getId());
    }

    @GetMapping("/conversations")
    public List<DirectConversationResponse> conversations(
            @AuthenticationPrincipal UserPrincipal principal) {
        return service.conversations(principal.getId());
    }

    @PostMapping("/conversations")
    public DirectConversationResponse startOrGet(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StartDirectConversationRequest request) {
        return service.startOrGet(principal.getId(), request.otherUserId());
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public List<DirectMessageResponse> messages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long conversationId,
            @RequestParam(defaultValue = "50") int limit) {
        return service.messages(principal.getId(), conversationId, limit);
    }

    @PostMapping("/conversations/{conversationId}/messages")
    public DirectMessageResponse send(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long conversationId,
            @Valid @RequestBody SendDirectMessageRequest request) {
        return service.send(
                principal.getId(), conversationId, request.content());
    }

    @PostMapping("/conversations/{conversationId}/messages/{messageId}/delivered")
    public void markDelivered(@AuthenticationPrincipal UserPrincipal principal,
                              @PathVariable Long conversationId,
                              @PathVariable Long messageId) {
        service.markDelivered(principal.getId(), conversationId, messageId);
    }

    @PostMapping("/conversations/{conversationId}/read")
    public void markConversationRead(@AuthenticationPrincipal UserPrincipal principal,
                                     @PathVariable Long conversationId) {
        service.markConversationRead(principal.getId(), conversationId);
    }
}
