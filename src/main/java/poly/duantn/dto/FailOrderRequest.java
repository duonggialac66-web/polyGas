package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO shipper đánh dấu đơn hàng giao thất bại (bắt buộc nhập lý do)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FailOrderRequest {

    @NotBlank(message = "Vui lòng nhập lý do giao hàng thất bại")
    @Size(max = 500, message = "Lý do giao thất bại tối đa 500 ký tự")
    private String reason;
}
