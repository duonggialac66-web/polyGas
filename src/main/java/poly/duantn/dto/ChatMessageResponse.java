package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.ChatMessage;
import poly.duantn.entity.enums.ChatSenderType;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageResponse {

    private UUID id;
    private UUID conversationId;
    private UUID senderId;
    private String senderName;
    private ChatSenderType senderType;
    private String content;
    private Boolean isRead;
    private LocalDateTime sentAt;

    public static ChatMessageResponse fromEntity(ChatMessage entity) {
        if (entity == null) {
            return null;
        }
        String senderName;
        if (entity.getSenderType() == ChatSenderType.BOT) {
            senderName = "Trợ lý PolyGas";
        } else if (entity.getSender() != null) {
            senderName = entity.getSender().getName();
        } else {
            senderName = entity.getSenderType() == ChatSenderType.STAFF ? "CSKH PolyGas" : "Khách hàng";
        }
        return ChatMessageResponse.builder()
                .id(entity.getId())
                .conversationId(entity.getConversation() != null ? entity.getConversation().getId() : null)
                .senderId(entity.getSender() != null ? entity.getSender().getId() : null)
                .senderName(senderName)
                .senderType(entity.getSenderType())
                .content(entity.getContent())
                .isRead(Boolean.TRUE.equals(entity.getIsRead()))
                .sentAt(entity.getSentAt())
                .build();
    }
}
