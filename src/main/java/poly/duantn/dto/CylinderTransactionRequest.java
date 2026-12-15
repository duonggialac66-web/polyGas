package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.CylinderTransactionType;

import java.util.UUID;

/**
 * Phase 4 - P4-4: Yêu cầu ghi nhận giao dịch vỏ.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CylinderTransactionRequest {

    @NotNull(message = "Vui lòng chọn khách hàng")
    private UUID customerId;

    private UUID orderId;

    private UUID inventoryId;

    /** Có thể bỏ trống nếu đã có inventoryId hoặc là vỏ lạ. */
    private String cylinderType;

    private CylinderCondition condition;

    @NotNull(message = "Vui lòng chọn loại giao dịch")
    private CylinderTransactionType type;

    @NotNull(message = "Vui lòng nhập số lượng")
    @Min(value = 1, message = "Số lượng phải lớn hơn 0")
    private Integer quantity;

    private Double amount;

    private String note;

    /** Khuyến khích client truyền để chống ghi trùng khi retry. */
    private String idempotencyKey;
}
