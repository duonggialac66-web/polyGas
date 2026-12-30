package poly.duantn.service;

import poly.duantn.entity.enums.PermissionCode;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Phase 6A - P6A-2: Dịch vụ phân giải quyền hiệu lực của người dùng.
 *
 * <p>Quyền được hợp từ tất cả vai trò còn hiệu lực. Kết quả được cache ngắn
 * ({@code 60s}) và có thể bị xóa ngay bằng {@link #invalidate(UUID)} khi
 * gán/thu hồi vai trò.</p>
 */
public interface AuthorizationService {

    /** Tập quyền hiệu lực của người dùng. */
    Set<PermissionCode> getPermissions(UUID userId);

    /** Người dùng có quyền {@code code} hay không. */
    boolean has(UUID userId, PermissionCode code);

    /**
     * Danh sách authority để đưa vào SecurityContext: {@code ROLE_<CODE>} của các
     * vai trò hiệu lực và {@code PERM_<CODE>} của các quyền hiệu lực.
     */
    Set<String> getAuthorityStrings(UUID userId);

    /** Mã các vai trò còn hiệu lực (OWNER, ADMIN, ...). */
    Set<String> getRoleCodes(UUID userId);

    /** Bản đồ mã vai trò -> tên hiển thị từ DB (vd: WAREHOUSE_MANAGER -> "Quản lý kho"). */
    default Map<String, String> getRoleDisplayMap(UUID userId) {
        return Collections.emptyMap();
    }

    /** Xóa cache của người dùng (gọi sau khi đổi vai trò/quyền). */
    void invalidate(UUID userId);

    /** Xóa toàn bộ cache (dùng khi đổi cấu hình quyền của vai trò). */
    void invalidateAll();
}
