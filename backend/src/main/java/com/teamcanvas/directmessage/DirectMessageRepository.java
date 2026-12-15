package com.teamcanvas.directmessage;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}