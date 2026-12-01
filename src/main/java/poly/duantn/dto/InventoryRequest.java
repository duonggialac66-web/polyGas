package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload tạo mới / cập nhật loại bình gas trong kho
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryRequest {

    @NotBlank(message = "Tên loại bình gas không được để trống")
    @Size(max = 100, message = "Tên loại bình gas tối đa 100 ký tự")
    private String containerType;

    @Min(value = 0, message = "Số lượng bình đầy không được âm")
    private Integer fullQuantity;

    @Min(value = 0, message = "Số lượng vỏ rỗng không được âm")
    private Integer emptyQuantity;

    @Min(value = 0, message = "Ngưỡng cảnh báo không được âm")
    private Integer warningThreshold;

    @Min(value = 0, message = "Giá tham khảo tối thiểu không được âm")
    private Double defaultMinPrice;

    @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
    private String description;

    @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
    private String imageUrl;
}
