package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Chi tiết hoa hồng sản lượng theo từng loại bình gas trong kỳ
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryCommissionItemResponse {

    private UUID inventoryId;
    private String containerType;
    private Integer quantity;
    private Double commissionPerUnit;
    private Double unitCommissionTotal;
    private Integer milestoneBonusThreshold;
    private Double milestoneBonusAmount;
    private Boolean milestoneAchieved;
    private Double totalCommission;
}
