package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO nhận và bắt lỗi tạo mới / cập nhật bảng giá riêng cho từng khách hàng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerPriceRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Vui lòng chọn khách hàng áp dụng giá riêng")
    private UUID customerId;

    @NotNull(message = "Vui lòng chọn loại bình gas")
    private UUID inventoryId;

    @NotNull(message = "Giá bán riêng không được để trống")
    @PositiveOrZero(message = "Giá bán riêng không được là số âm")
    private Double currentPrice;
}
