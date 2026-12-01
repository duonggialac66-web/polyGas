package poly.duantn.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO nhận và bắt lỗi từng dòng sản phẩm trong đơn đặt gas của khách hàng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderItemRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Vui lòng chọn loại bình gas cần đặt")
    private UUID inventoryId;

    @NotNull(message = "Số lượng bình đặt không được để trống")
    @Min(value = 1, message = "Số lượng bình đặt phải từ 1 trở lên")
    @Max(value = 500, message = "Số lượng mỗi mặt hàng không được vượt quá 500 bình")
    private Integer quantity;

    /**
     * Đơn giá (tùy chọn: nếu null hoặc do khách tự đặt, hệ thống tự lấy theo CustomerPrice hoặc defaultMinPrice)
     */
    @PositiveOrZero(message = "Đơn giá sản phẩm không được là số âm")
    private Double unitPrice;
}
