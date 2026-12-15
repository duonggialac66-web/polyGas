package poly.duantn.service;

import poly.duantn.entity.enums.DataScope;
import poly.duantn.entity.enums.PermissionCode;

import java.util.UUID;

/**
 * Phase 6B - P6B-1: Phân giải và kiểm tra phạm vi dữ liệu theo quyền.
 */
public interface DataScopeService {

    /** Phạm vi hiệu lực của người dùng đang đăng nhập cho một quyền. */
    DataScope currentScope(PermissionCode permission);

    /** Phạm vi hiệu lực của một người dùng cụ thể. */
    DataScope scopeFor(UUID userId, PermissionCode permission);

    /** Quyền có phạm vi toàn cửa hàng hay không. */
    boolean isStoreWide(PermissionCode permission);

    /** Quyền có phạm vi danh mục khách hàng (portfolio) hay không. */
    boolean isPortfolioScoped(PermissionCode permission);

    /** Người dùng hiện tại có được truy cập khách hàng này không. */
    boolean canAccessCustomer(UUID customerId, PermissionCode permission);

    /** Bản ghi có được phân công cho người dùng hiện tại không. */
    boolean canAccessAssignedRecord(UUID assignedUserId, PermissionCode permission);

    /**
     * Gán khách hàng vừa tạo vào portfolio của người dùng hiện tại nếu quyền
     * tương ứng đang ở scope {@code CUSTOMER_PORTFOLIO}. Không làm gì nếu không
     * phải sales hoặc khách đã có trong portfolio.
     */
    void bindCurrentUserToPortfolio(UUID customerId);

    /** ID người dùng đang đăng nhập, {@code null} nếu chưa xác thực. */
    UUID currentUserId();
}
