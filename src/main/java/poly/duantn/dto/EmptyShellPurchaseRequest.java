package poly.duantn.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Yêu cầu ghi nhận phiếu mua vỏ bình rỗng.
 * Truyền {@code inventoryId} hoặc {@code containerType} để xác định loại bình.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmptyShellPurchaseRequest {

    private UUID inventoryId;

    private String containerType;

    /** Nhà cung cấp bán vỏ (bắt buộc nếu còn nợ). */
    private UUID supplierId;

    @NotNull(message = "Vui lòng nhập số lượng vỏ mua")
    @Min(value = 1, message = "Số lượng vỏ phải lớn hơn 0")
    private Integer quantity;

    @NotNull(message = "Vui lòng nhập đơn giá vỏ")
    @DecimalMin(value = "0", message = "Đơn giá không được âm")
    private Double unitPrice;

    private LocalDate purchaseDate;

    @DecimalMin(value = "0", message = "Số tiền đã trả không được âm")
    private Double paidAmount;

    private String note;
}
