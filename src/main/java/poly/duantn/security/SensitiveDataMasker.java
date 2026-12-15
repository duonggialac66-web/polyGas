package poly.duantn.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import poly.duantn.entity.enums.PermissionCode;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Phase 6B - P6B-6: Che giấu (masking) các trường dữ liệu nhạy cảm theo quyền.
 *
 * <p>Lớp tiện ích tĩnh để có thể dùng ngay trong {@code fromEntity} của DTO mà
 * không cần inject bean. Quyền được đọc từ {@code SecurityContext} (do
 * {@code JwtAuthenticationFilter} nạp sẵn {@code PERM_*}).</p>
 *
 * <p>Khi <b>chưa có</b> ngữ cảnh xác thực (job nội bộ, unit test) thì không che
 * dữ liệu — giữ nguyên hành vi cũ. Khi đã xác thực mà thiếu quyền thì trả
 * {@code null}.</p>
 */
public final class SensitiveDataMasker {

    private SensitiveDataMasker() {
    }

    /** Người dùng hiện tại có quyền {@code code} hay không. */
    public static boolean currentUserHas(PermissionCode code) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return true;
        }
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (authorities.contains("ROLE_OWNER") || authorities.contains("ROLE_ADMIN")) {
            return true;
        }
        return code != null && authorities.contains(code.authority());
    }

    /** Ẩn giá vốn nếu thiếu {@code COST_VIEW}. */
    public static Double maskCost(Double cost) {
        if (cost == null) {
            return null;
        }
        return currentUserHas(PermissionCode.COST_VIEW) ? cost : null;
    }

    /** Ẩn lợi nhuận nếu thiếu {@code PROFIT_VIEW}. */
    public static Double maskProfit(Double profit) {
        if (profit == null) {
            return null;
        }
        return currentUserHas(PermissionCode.PROFIT_VIEW) ? profit : null;
    }
}
