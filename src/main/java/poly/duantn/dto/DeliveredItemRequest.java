package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Phase 3 - P3-4: Số lượng thực giao của một dòng hàng.
 * Dùng cho giao một phần: chỉ ghi lượng khách thực nhận.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveredItemRequest {

    /** ID dòng hàng trong đơn (CustomerOrderItemEntity.id) */
    @NotNull(message = "Thiếu id dòng hàng cần xác nhận số lượng giao")
    private UUID orderItemId;

    /** Số lượng thực giao của dòng này, từ 0 đến số lượng đặt */
    @NotNull(message = "Vui lòng nhập số lượng thực giao")
    @Min(value = 0, message = "Số lượng thực giao không được là số âm")
    private Integer deliveredQuantity;
}
