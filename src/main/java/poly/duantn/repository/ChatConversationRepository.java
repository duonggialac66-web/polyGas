package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import poly.duantn.entity.ChatConversation;
import poly.duantn.entity.enums.ChatConversationMode;
import poly.duantn.entity.enums.ChatConversationStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {

    @EntityGraph(attributePaths = {"customer", "staff"})
    Optional<ChatConversation> findFirstByCustomerIdAndStatusOrderByUpdatedAtDesc(
            UUID customerId, ChatConversationStatus status);

    @EntityGraph(attributePaths = {"customer", "staff"})
    List<ChatConversation> findAllByOrderByUpdatedAtDesc();

    @EntityGraph(attributePaths = {"customer", "staff"})
    List<ChatConversation> findByModeAndStatusAndWaitingNoticeSentFalseAndLastCustomerMessageAtBefore(
            ChatConversationMode mode, ChatConversationStatus status, LocalDateTime cutoff);
}
