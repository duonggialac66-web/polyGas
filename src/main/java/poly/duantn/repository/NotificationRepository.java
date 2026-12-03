package poly.duantn.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.Notification;

import java.util.List;
import java.util.UUID;

/**
 * Repository quản lý thông báo người dùng
 */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /**
     * Lấy toàn bộ thông báo của người nhận sắp xếp mới nhất trước
     */
    @EntityGraph(attributePaths = {"recipient"})
    List<Notification> findByRecipientIdOrderByCreatedAtDesc(UUID recipientId);

    /**
     * Lấy danh sách thông báo chưa đọc của người nhận
     */
    @EntityGraph(attributePaths = {"recipient"})
    List<Notification> findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(UUID recipientId);

    /**
     * Đếm số lượng thông báo chưa đọc của người nhận
     */
    long countByRecipientIdAndIsReadFalse(UUID recipientId);
}
