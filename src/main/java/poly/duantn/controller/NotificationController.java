package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.NotificationResponse;
import poly.duantn.entity.Notification;
import poly.duantn.entity.User;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.NotificationRepository;
import poly.duantn.repository.UserRepository;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST Controller quản lý Thông báo (Notification) cho người dùng
 * Endpoints:
 * - GET /api/v1/notifications
 * - GET /api/v1/notifications/unread-count
 * - PUT /api/v1/notifications/{id}/read
 */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    /**
     * Lấy danh sách thông báo của người dùng hiện tại (hoặc theo recipientId truyền vào)
     * GET /api/v1/notifications
     */
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications(
            @RequestParam(required = false) UUID recipientId,
            @RequestParam(required = false, defaultValue = "false") boolean unreadOnly,
            Authentication authentication
    ) {
        UUID targetRecipientId = resolveRecipientId(recipientId, authentication);

        List<Notification> notifications = unreadOnly
                ? notificationRepository.findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(targetRecipientId)
                : notificationRepository.findByRecipientIdOrderByCreatedAtDesc(targetRecipientId);

        List<NotificationResponse> responses = notifications.stream()
                .map(NotificationResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(responses, "Lấy danh sách thông báo thành công"));
    }

    /**
     * Đếm số lượng thông báo chưa đọc của người dùng
     * GET /api/v1/notifications/unread-count
     */
    @GetMapping("/unread-count")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(
            @RequestParam(required = false) UUID recipientId,
            Authentication authentication
    ) {
        UUID targetRecipientId = resolveRecipientId(recipientId, authentication);
        long count = notificationRepository.countByRecipientIdAndIsReadFalse(targetRecipientId);
        return ResponseEntity.ok(ApiResponse.ok(
                Map.of("unreadCount", count),
                "Lấy số lượng thông báo chưa đọc thành công"
        ));
    }

    /**
     * Đánh dấu thông báo đã đọc
     * PUT /api/v1/notifications/{id}/read
     */
    @PutMapping("/{id}/read")
    @Transactional
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(@PathVariable UUID id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Thông báo", "id", id));

        notification.setIsRead(true);
        Notification saved = notificationRepository.save(notification);
        log.info("Đã đánh dấu đã đọc thông báo ID: {}", id);

        return ResponseEntity.ok(ApiResponse.ok(
                NotificationResponse.fromEntity(saved),
                "Đã đánh dấu đã đọc thông báo"
        ));
    }

    /**
     * Đánh dấu tất cả thông báo chưa đọc của người dùng hiện tại là đã đọc
     * PUT /api/v1/notifications/read-all
     */
    @PutMapping("/read-all")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllAsRead(Authentication authentication) {
        UUID targetRecipientId = resolveRecipientId(null, authentication);
        int updated = notificationRepository.markAllAsRead(targetRecipientId);
        log.info("Đã đánh dấu {} thông báo là đã đọc cho người nhận {}", updated, targetRecipientId);
        return ResponseEntity.ok(ApiResponse.ok(
                Map.of("updated", updated),
                "Đã đánh dấu tất cả thông báo là đã đọc"
        ));
    }

    private UUID resolveRecipientId(UUID recipientId, Authentication authentication) {
        if (recipientId != null) {
            return recipientId;
        }
        if (authentication != null && authentication.getName() != null) {
            User user = userRepository.findByUsername(authentication.getName())
                    .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", authentication.getName()));
            return user.getId();
        }
        throw new BadRequestException("Không xác định được người nhận thông báo");
    }
}
