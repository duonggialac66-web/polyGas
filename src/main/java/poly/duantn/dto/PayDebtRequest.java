package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.PaymentMethod;

/**
 * DTO yêu cầu thu nợ từ khách hàng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayDebtRequest {

    /**
     * Số tiền khách trả thêm trong đợt thu này
     */
    @NotNull(message = "Vui lòng nhập số tiền thanh toán")
    @Positive(message = "Số tiền thanh toán phải lớn hơn 0")
    private Double amountPaid;

    /**
     * Phương thức thu nợ: CASH (mặc định) hoặc TRANSFER
     */
    private PaymentMethod paymentMethod;

    /**
     * Ghi chú thu nợ (tùy chọn)
     */
    private String notes;
}
