package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.ChatConversationMode;
import poly.duantn.entity.enums.ChatConversationStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatConversationResponse {

    private UUID id;
    private UUID customerId;
    private String customerName;
    private String customerPhone;
    private String customerUsername;
    private UUID staffId;
    private String staffName;
    private ChatConversationMode mode;
    private ChatConversationStatus status;
    private LocalDateTime lastCustomerMessageAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private long unreadCount;
    private String lastMessagePreview;
    private List<ChatMessageResponse> messages;
    private List<ChatTemplateDto> quickReplies;
}
