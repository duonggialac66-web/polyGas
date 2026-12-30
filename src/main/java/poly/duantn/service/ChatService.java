package poly.duantn.service;

import poly.duantn.dto.*;

import java.util.List;
import java.util.UUID;

public interface ChatService {

    ChatConversationResponse getOrCreateMyConversation(String username);

    ChatConversationResponse sendCustomerMessage(String username, ChatSendMessageRequest request);

    List<ChatConversationResponse> getConversationsForStaff();

    ChatConversationResponse getConversationMessagesForStaff(UUID conversationId);

    ChatConversationResponse replyAsStaff(UUID conversationId, String staffUsername, ChatSendMessageRequest request);

    ChatConversationResponse updateConversationMode(UUID conversationId, String staffUsername, ChatModeUpdateRequest request);

    List<ChatTemplateDto> getTemplates(boolean activeOnly);

    ChatTemplateDto saveTemplate(UUID id, ChatTemplateDto dto);

    void deleteTemplate(UUID id);

    void sendTypingStatus(UUID conversationId, String username, boolean typing);

    int processWaitingStaffTimeouts();
}
