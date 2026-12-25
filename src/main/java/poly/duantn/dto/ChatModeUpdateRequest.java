package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.ChatConversationMode;
import poly.duantn.entity.enums.ChatConversationStatus;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatModeUpdateRequest {
    private ChatConversationMode mode;
    private ChatConversationStatus status;
}
