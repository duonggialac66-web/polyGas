package poly.duantn.aspect;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Phase 6B - P6B-3: Đánh dấu method nghiệp vụ cần ghi nhật ký kiểm toán.
 *
 * <pre>{@code
 * @Audit(action = "PO_SUBMIT", entity = "PurchaseOrder")
 * }</pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Audit {

    /** Mã hành động, ví dụ {@code PO_SUBMIT}. */
    String action();

    /** Loại đối tượng, ví dụ {@code PurchaseOrder}. */
    String entity();
}
