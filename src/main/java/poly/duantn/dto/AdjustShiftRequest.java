package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO admin yêu cầu shipper điều chỉnh lại báo cáo cuối ca
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdjustShiftRequest {

    @NotBlank(message = "Vui lòng nhập lý do yêu cầu điều chỉnh")
    @Size(max = 500, message = "Lý do điều chỉnh tối đa 500 ký tự")
    private String reason;
}
