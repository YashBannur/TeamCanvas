ALTER TABLE direct_messages
    ADD COLUMN delivered_at TIMESTAMP(6) NULL;

ALTER TABLE direct_messages
    ADD COLUMN read_at TIMESTAMP(6) NULL;

CREATE INDEX idx_direct_messages_unread
    ON direct_messages (conversation_id, sender_id, read_at);
