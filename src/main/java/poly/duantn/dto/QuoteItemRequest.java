package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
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
    @PositiveOrZero(message = "Đơn giá báo giá không được là số âm")
    private Double unitPrice;
}
