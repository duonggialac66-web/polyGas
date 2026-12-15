package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.PaymentMethod;

import java.util.UUID;

/**
 * Phase 3 - P3-4: Yêu cầu ghi nhận shipper đã thu tiền COD của một đơn.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @NotNull(message = "Vui lòng chọn đơn hàng")
    private UUID orderId;

    @NotNull(message = "Vui lòng nhập số tiền thu")
    @Min(value = 1, message = "Số tiền thu phải lớn hơn 0")
    private Double amount;

    /** Mặc định CASH nếu không truyền */
    private PaymentMethod method;

    /** Số giao dịch chuyển khoản / mã thẻ (tùy chọn) */
    private String referenceNumber;

    private String note;

    /**
     * Khóa chống trùng. Nếu bỏ trống, hệ thống sinh theo đơn + số tiền + thời điểm
     * để tránh tạo trùng khi client retry trong cùng một giây.
     */
    private String idempotencyKey;
}
