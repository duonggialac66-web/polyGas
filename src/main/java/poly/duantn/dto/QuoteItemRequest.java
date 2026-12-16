package poly.duantn.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO admin dùng để báo giá từng dòng sản phẩm khi xử lý đơn chờ báo giá
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuoteItemRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Vui lòng chọn loại bình gas")
    private UUID inventoryId;

    @NotNull(message = "Đơn giá báo giá không được để trống")
    @DecimalMin(value = "1000", message = "Đơn giá báo giá không được nhỏ hơn 1.000 ₫")
    private Double unitPrice;
}
