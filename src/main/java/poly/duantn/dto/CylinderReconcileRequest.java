package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Phase 4 - P4-4: Yêu cầu đối chiếu công nợ vỏ thực tế.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CylinderReconcileRequest {

    @NotNull(message = "Vui lòng chọn khách hàng")
    private UUID customerId;

    @NotBlank(message = "Vui lòng chọn loại bình")
    private String cylinderType;

    @NotNull(message = "Vui lòng nhập số vỏ thực tế")
    @Min(value = 0, message = "Số vỏ thực tế không được là số âm")
    private Integer actualQuantity;

    @NotBlank(message = "Vui lòng nhập lý do đối chiếu")
    private String reason;
}
