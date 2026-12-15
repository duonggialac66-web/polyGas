package poly.duantn.security;

import poly.duantn.entity.enums.PermissionCode;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Phase 6A - P6A-5: Yêu cầu quyền cho endpoint.
 *
 * <p>Ví dụ:
 * <pre>{@code
 * @RequirePermission(PermissionCode.CUSTOMER_CREATE)
 * @RequirePermission({PermissionCode.COD_VIEW, PermissionCode.COD_RECONCILE}, logical = Logical.OR)
 * }</pre>
 * Thiếu quyền → {@code AccessDeniedException} → handler toàn cục trả JSON 403.
 * </p>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {

    /** Danh sách mã quyền cần kiểm tra. */
    PermissionCode[] value();

    /** Cách kết hợp khi có nhiều quyền. */
    Logical logical() default Logical.AND;

    enum Logical {
        AND,
        OR
    }
}
