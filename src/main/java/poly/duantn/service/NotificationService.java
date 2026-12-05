package poly.duantn.service;

import java.util.UUID;

/**
 * Dịch vụ gửi thông báo trong hệ thống (ghi bản ghi Notification cho người nhận)
 */
public interface NotificationService {

    /**
     * Gửi một thông báo cho người dùng.
     * Lỗi khi gửi không được làm hỏng nghiệp vụ đang xử lý (best-effort).
     *
     * @param recipientId người nhận
     * @param title       tiêu đề ngắn
     * @param message     nội dung chi tiết
     * @param type        loại thông báo (ORDER, DEBT, STOCK, SYSTEM...)
     * @param referenceId id bản ghi liên quan (đơn hàng, phiếu kho...) dạng chuỗi
     */
    void notifyUser(UUID recipientId, String title, String message, String type, String referenceId);
}
