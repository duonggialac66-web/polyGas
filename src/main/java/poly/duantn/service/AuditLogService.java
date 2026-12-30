package poly.duantn.service;

import poly.duantn.dto.AuditLogResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.AuditLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Phase 6B - P6B-2: Ghi và tra cứu nhật ký kiểm toán.
 */
public interface AuditLogService {

    /**
     * Ghi một bản ghi audit. Mọi lỗi serialize/ghi log đều bị nuốt để không làm
     * hỏng transaction nghiệp vụ chính.
     */
    void record(String actionCode, String entityType, UUID entityId,
                Object before, Object after, String reason, String source);

    /** Ghi audit với người thực hiện xác định trước (dùng cho aspect). */
    void recordForActor(UUID actorUserId, String actionCode, String entityType, UUID entityId,
                        Object before, Object after, String reason, String source);

    /** Tra cứu audit theo bộ lọc (tất cả tham số đều có thể null). */
    List<AuditLog> search(String actionCode, String entityType, UUID entityId,
                          LocalDateTime from, LocalDateTime to);

    /** Tra cứu nhật ký kiểm toán phân trang kèm thông tin người thực hiện (chỉ đọc). */
    PageResponse<AuditLogResponse> searchPaged(UUID actorUserId, String actorKeyword,
                                               String actionCode, String entityType, UUID entityId,
                                               LocalDateTime from, LocalDateTime to,
                                               int page, int size);
}
