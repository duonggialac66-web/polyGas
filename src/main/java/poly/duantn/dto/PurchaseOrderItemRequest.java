package poly.duantn.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO nhận từng dòng sản phẩm bình gas trong đơn đặt hàng NCC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderItemRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Tên loại gas (từ danh sách NCC cung cấp) */
    private String gasTypeName;

    /** ID tồn kho (nullable - sẽ được set khi nhập kho) */
    private UUID inventoryId;

    @NotNull(message = "Số lượng nhập không được để trống")
    @Min(value = 1, message = "Số lượng nhập phải lớn hơn 0")
    private Integer quantity;

    @Min(value = 0, message = "Số lượng vỏ đổi không được âm")
    @Builder.Default
    private Integer emptyExchangedQty = 0;

    @Min(value = 0, message = "Số lượng vỏ nợ không được âm")
    @Builder.Default
    private Integer emptyOwedQty = 0;

    @NotNull(message = "Đơn giá nhập không được để trống")
    @DecimalMin(value = "0.0", message = "Đơn giá nhập không được âm")
    private Double unitPrice;
}
