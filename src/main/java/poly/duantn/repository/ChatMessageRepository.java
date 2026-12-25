package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import poly.duantn.entity.ChatMessage;
import poly.duantn.entity.enums.ChatSenderType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    @EntityGraph(attributePaths = {"sender"})
    List<ChatMessage> findByConversationIdOrderBySentAtAsc(UUID conversationId);

    Optional<ChatMessage> findFirstByConversationIdOrderBySentAtDesc(UUID conversationId);

    long countByConversationIdAndSenderTypeAndIsReadFalse(UUID conversationId, ChatSenderType senderType);

    boolean existsByConversationIdAndSenderTypeAndSentAtAfter(
            UUID conversationId, ChatSenderType senderType, LocalDateTime after);

    @Modifying
    @Query("UPDATE ChatMessage m SET m.isRead = true WHERE m.conversation.id = :conversationId AND m.senderType = :senderType AND m.isRead = false")
    int markMessagesAsReadByConversationAndSenderType(
            @Param("conversationId") UUID conversationId,
            @Param("senderType") ChatSenderType senderType);
}
