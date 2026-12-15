package com.teamcanvas.directmessage;

import com.teamcanvas.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "direct_conversations",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_direct_conversation_users",
        columnNames = {"user_low_id", "user_high_id"}
    )
)
public class DirectConversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_low_id", nullable = false, updatable = false)
    private User userLow;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_high_id", nullable = false, updatable = false)
    private User userHigh;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_message_at")
    private Instant lastMessageAt;

    protected DirectConversation() {
    }

    public DirectConversation(User userLow, User userHigh) {
        this.userLow = userLow;
        this.userHigh = userHigh;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public User getUserLow() {
        return userLow;
    }

    public User getUserHigh() {
        return userHigh;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastMessageAt() {
        return lastMessageAt;
    }

    public void setLastMessageAt(Instant lastMessageAt) {
        this.lastMessageAt = lastMessageAt;
    }
}