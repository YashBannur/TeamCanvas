package com.teamcanvas.directmessage;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;

public interface DirectMessageRepository
        extends JpaRepository<DirectMessage, Long> {

    @Query("""
        select message
        from DirectMessage message
        join fetch message.sender
        where message.conversation.id = :conversationId
        order by message.createdAt desc, message.id desc
        """)
    List<DirectMessage> findLatest(
            @Param("conversationId") Long conversationId,
            Pageable pageable);

    @Query("select count(message) from DirectMessage message "
            + "where message.conversation.id = :conversationId "
            + "and message.sender.id <> :userId and message.readAt is null")
    long countUnread(@Param("conversationId") Long conversationId, @Param("userId") Long userId);

    @Query("select message from DirectMessage message join fetch message.sender "
            + "where message.conversation.id = :conversationId and message.sender.id <> :userId "
            + "and message.readAt is null order by message.id")
    List<DirectMessage> findUnreadForRecipient(@Param("conversationId") Long conversationId,
                                                @Param("userId") Long userId);

    @Query("select message from DirectMessage message join fetch message.sender "
            + "where message.conversation.id = :conversationId and message.sender.id <> :userId "
            + "and message.deliveredAt is null order by message.id")
    List<DirectMessage> findUndeliveredForRecipient(@Param("conversationId") Long conversationId,
                                                     @Param("userId") Long userId);

    @Query("select message from DirectMessage message join fetch message.sender "
            + "where message.id = :messageId and message.conversation.id = :conversationId")
    java.util.Optional<DirectMessage> findMessage(@Param("conversationId") Long conversationId,
                                                   @Param("messageId") Long messageId);
}
