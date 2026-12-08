package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO nhận dữ liệu cấu hình hoa hồng theo loại bình gas
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryConfigRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Loại bình gas (inventoryId) không được để trống")
    private UUID inventoryId;

    @NotNull(message = "Mức hoa hồng mỗi bình không được để trống")
    @Min(value = 0, message = "Hoa hồng mỗi bình phải >= 0")
    private Double commissionPerUnit;

    @Min(value = 1, message = "Ngưỡng sản lượng thưởng mốc phải >= 1")
    private Integer milestoneBonusThreshold;

    @Min(value = 0, message = "Tiền thưởng đạt mốc phải >= 0")
    private Double milestoneBonusAmount;
}
