CREATE TABLE direct_conversations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_low_id BIGINT NOT NULL,
    user_high_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    last_message_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_direct_conversation_users
        UNIQUE (user_low_id, user_high_id),
    CONSTRAINT chk_direct_conversation_user_order
        CHECK (user_low_id < user_high_id),
    CONSTRAINT fk_direct_conversation_low_user
        FOREIGN KEY (user_low_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_direct_conversation_high_user
        FOREIGN KEY (user_high_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_direct_conversation_low (user_low_id, last_message_at),
    INDEX idx_direct_conversation_high (user_high_id, last_message_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE direct_messages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    content VARCHAR(4000) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_direct_message_conversation
        FOREIGN KEY (conversation_id) REFERENCES direct_conversations(id) ON DELETE CASCADE,
    CONSTRAINT fk_direct_message_sender
        FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_direct_message_conversation_created
        (conversation_id, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;