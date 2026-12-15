package com.teamcanvas.directmessage;

import com.teamcanvas.directmessage.dto.DirectMessageContactResponse;
import com.teamcanvas.workspace.WorkspaceMember;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DirectConversationRepository
        extends JpaRepository<DirectConversation, Long> {

    @Query("""
        select conversation
        from DirectConversation conversation
        join fetch conversation.userLow
        join fetch conversation.userHigh
        where conversation.userLow.id = :userId
           or conversation.userHigh.id = :userId
        order by coalesce(conversation.lastMessageAt, conversation.createdAt) desc
        """)
    List<DirectConversation> findAllForUser(@Param("userId") Long userId);

    @Query("""
        select conversation
        from DirectConversation conversation
        join fetch conversation.userLow
        join fetch conversation.userHigh
        where conversation.id = :conversationId
        """)
    Optional<DirectConversation> findDetailedById(
            @Param("conversationId") Long conversationId);

    Optional<DirectConversation> findByUserLow_IdAndUserHigh_Id(
            Long userLowId, Long userHighId);

    @Query("""
        select count(conversation)
        from DirectConversation conversation
        where conversation.id = :conversationId
          and (conversation.userLow.id = :userId
               or conversation.userHigh.id = :userId)
        """)
    long countParticipation(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId);

    @Query("""
        select count(distinct mine.workspace.id)
        from WorkspaceMember mine, WorkspaceMember other
        where mine.user.id = :userId
          and other.user.id = :otherUserId
          and other.workspace.id = mine.workspace.id
        """)
    long countSharedWorkspaces(
            @Param("userId") Long userId,
            @Param("otherUserId") Long otherUserId);

    @Query("""
        select distinct new com.teamcanvas.directmessage.dto.DirectMessageContactResponse(
            other.user.id, other.user.name, other.user.email
        )
        from WorkspaceMember mine, WorkspaceMember other
        where mine.user.id = :userId
          and other.workspace.id = mine.workspace.id
          and other.user.id <> :userId
        order by other.user.name
        """)
    List<DirectMessageContactResponse> findContacts(
            @Param("userId") Long userId);
}