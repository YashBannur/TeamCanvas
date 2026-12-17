ALTER TABLE direct_messages
    ADD COLUMN delivered_at TIMESTAMP(6) NULL,
    ADD COLUMN read_at TIMESTAMP(6) NULL,
    ADD INDEX idx_direct_messages_unread (conversation_id, sender_id, read_at);
