package poly.duantn.service;

import poly.duantn.dto.ApprovalRequestResponse;
import poly.duantn.entity.ApprovalRequest;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.ApprovalType;

import java.util.List;
import java.util.UUID;

/**
 * Phase 6B - P6B-4: Dịch vụ kiểm tra ngưỡng và quản lý yêu cầu phê duyệt.
 */
public interface ApprovalService {

    /**
     * Kiểm tra xem giá trị nghiệp vụ có vượt ngưỡng cấu hình hay không.
     * Nếu vượt ngưỡng, tự động tạo {@link ApprovalRequest} trạng thái {@code PENDING}
     * và trả về {@code true}.
     */
    boolean checkAndRequest(ApprovalType type, String entityType, UUID entityId,
                            Double amount, String reason, String username);

    /** Duyệt yêu cầu phê duyệt. */
    ApprovalRequestResponse approve(UUID requestId, String comment, String username);

    /** Từ chối yêu cầu phê duyệt. */
    ApprovalRequestResponse reject(UUID requestId, String comment, String username);

    /** Tra cứu danh sách yêu cầu phê duyệt. */
    List<ApprovalRequestResponse> search(ApprovalStatus status, ApprovalType type);
}
