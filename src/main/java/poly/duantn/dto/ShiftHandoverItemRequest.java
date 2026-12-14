package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO một dòng hàng bàn giao cho shipper theo từng loại bình gas
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShiftHandoverItemRequest {

    @NotNull(message = "Vui lòng chọn loại bình gas bàn giao")
    private UUID inventoryId;

    @NotNull(message = "Số lượng bàn giao không được để trống")
    @Min(value = 1, message = "Số lượng bàn giao phải lớn hơn 0")
    private Integer quantity;
}
