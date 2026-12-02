package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO nhận dữ liệu chi tiết kiểm kê từng loại bình gas
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StocktakeItemRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Loại bình gas (inventoryId) không được để trống")
    private UUID inventoryId;

    @NotNull(message = "Số lượng bình đầy thực tế không được để trống")
    @Min(value = 0, message = "Số lượng bình đầy thực tế phải >= 0")
    private Integer actualFullQty;

    @NotNull(message = "Số lượng vỏ rỗng thực tế không được để trống")
    @Min(value = 0, message = "Số lượng vỏ rỗng thực tế phải >= 0")
    private Integer actualEmptyQty;

    @Size(max = 500, message = "Ghi chú dòng kiểm kê tối đa 500 ký tự")
    private String notes;
}
