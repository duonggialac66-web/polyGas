package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.ChatService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller cho tính năng Chat hỗ trợ Hybrid (Bot trả lời mẫu + CSKH real-time).
 * Không dùng @PreAuthorize; endpoint CSKH dùng @RequirePermission(CHAT_SUPPORT),
 * endpoint khách hàng khóa cứng theo người dùng đang đăng nhập trong ChatServiceImpl.
 */
@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    // ===== KÊNH KHÁCH HÀNG (/shop) =====

    @GetMapping("/my-conversation")
    public ResponseEntity<ApiResponse<ChatConversationResponse>> getMyConversation(Authentication authentication) {
        ChatConversationResponse data = chatService.getOrCreateMyConversation(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy hội thoại hỗ trợ thành công"));
    }

    @PostMapping("/my-conversation/messages")
    public ResponseEntity<ApiResponse<ChatConversationResponse>> sendCustomerMessage(
            Authentication authentication,
            @RequestBody ChatSendMessageRequest request) {
        ChatConversationResponse data = chatService.sendCustomerMessage(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.ok(data, "Gửi tin nhắn thành công"));
    }

    // ===== KÊNH CSKH =====

    @GetMapping("/conversations")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<List<ChatConversationResponse>>> getStaffConversations() {
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.getConversationsForStaff(), "Lấy danh sách hộp thư CSKH thành công"));
    }

    @GetMapping("/conversations/{id}/messages")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<ChatConversationResponse>> getConversationMessages(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.getConversationMessagesForStaff(id), "Lấy lịch sử tin nhắn thành công"));
    }

    @PostMapping("/conversations/{id}/reply")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<ChatConversationResponse>> replyAsStaff(
            @PathVariable UUID id,
            Authentication authentication,
            @RequestBody ChatSendMessageRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.replyAsStaff(id, authentication.getName(), request),
                "Gửi phản hồi CSKH thành công"));
    }

    @PatchMapping("/conversations/{id}/mode")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<ChatConversationResponse>> updateConversationMode(
            @PathVariable UUID id,
            Authentication authentication,
            @RequestBody ChatModeUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.updateConversationMode(id, authentication.getName(), request),
                "Cập nhật trạng thái hội thoại thành công"));
    }

    @GetMapping("/templates")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<List<ChatTemplateDto>>> getTemplates(
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.getTemplates(activeOnly), "Lấy danh sách mẫu trả lời thành công"));
    }

    @PostMapping("/templates")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<ChatTemplateDto>> createTemplate(@RequestBody ChatTemplateDto dto) {
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.saveTemplate(null, dto), "Tạo mẫu trả lời thành công"));
    }

    @PutMapping("/templates/{id}")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<ChatTemplateDto>> updateTemplate(
            @PathVariable UUID id,
            @RequestBody ChatTemplateDto dto) {
        return ResponseEntity.ok(ApiResponse.ok(
                chatService.saveTemplate(id, dto), "Cập nhật mẫu trả lời thành công"));
    }

    @DeleteMapping("/templates/{id}")
    @RequirePermission(PermissionCode.CHAT_SUPPORT)
    public ResponseEntity<ApiResponse<Void>> deleteTemplate(@PathVariable UUID id) {
        chatService.deleteTemplate(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Xóa mẫu trả lời thành công"));
    }

    // ===== TRẠNG THÁI ĐANG NHẬP TIN (CHỈ BROADCAST, KHÔNG LƯU DB) =====

    @PostMapping("/conversations/{id}/typing")
    public ResponseEntity<ApiResponse<Void>> updateTypingStatus(
            @PathVariable UUID id,
            Authentication authentication,
            @RequestBody(required = false) ChatTypingRequest request) {
        boolean typing = request != null && Boolean.TRUE.equals(request.getTyping());
        chatService.sendTypingStatus(id, authentication.getName(), typing);
        return ResponseEntity.ok(ApiResponse.ok(null, "OK"));
    }
}
