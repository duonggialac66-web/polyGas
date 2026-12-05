package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.Notification;
import poly.duantn.entity.User;
import poly.duantn.repository.NotificationRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.NotificationService;

import java.util.Optional;
import java.util.UUID;

/**
 * Cài đặt dịch vụ gửi thông báo: ghi bản ghi Notification, không chặn nghiệp vụ nếu lỗi
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyUser(UUID recipientId, String title, String message, String type, String referenceId) {
        if (recipientId == null || title == null || title.isBlank()) {
            return;
        }
        try {
            Optional<User> recipientOpt = userRepository.findById(recipientId);
            if (recipientOpt.isEmpty()) {
                log.warn("Không tìm thấy người nhận thông báo id={}", recipientId);
                return;
            }
            String safeMessage = (message == null || message.isBlank()) ? title : message.trim();
            Notification notification = Notification.builder()
                    .recipient(recipientOpt.get())
                    .title(title.trim())
                    .message(safeMessage)
                    .type((type == null || type.isBlank()) ? "SYSTEM" : type.trim())
                    .referenceId(referenceId)
                    .isRead(false)
                    .build();
            notificationRepository.save(notification);
        } catch (Exception ex) {
            // Gửi thông báo là phụ trợ: không được làm rollback nghiệp vụ chính
            log.warn("Không gửi được thông báo cho {}: {}", recipientId, ex.getMessage());
        }
    }
}
