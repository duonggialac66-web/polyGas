package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.SalaryConfig;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO trả về cấu hình hoa hồng theo loại bình gas
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryConfigResponse {

    private UUID id;
    private UUID inventoryId;
    private String containerType;
    private Double defaultMinPrice;
    private Double commissionPerUnit;
    private Integer milestoneBonusThreshold;
    private Double milestoneBonusAmount;
    private LocalDateTime updatedAt;

    public static SalaryConfigResponse fromEntity(SalaryConfig config) {
        if (config == null) {
            return null;
        }
        UUID invId = null;
        String containerType = null;
        Double defaultMinPrice = null;
        try {
            if (config.getInventory() != null) {
                invId = config.getInventory().getId();
                containerType = config.getInventory().getContainerType();
                defaultMinPrice = config.getInventory().getDefaultMinPrice();
            }
        } catch (Exception ignored) {
        }

        return SalaryConfigResponse.builder()
                .id(config.getId())
                .inventoryId(invId)
                .containerType(containerType)
                .defaultMinPrice(defaultMinPrice)
                .commissionPerUnit(config.getCommissionPerUnit())
                .milestoneBonusThreshold(config.getMilestoneBonusThreshold())
                .milestoneBonusAmount(config.getMilestoneBonusAmount())
                .updatedAt(config.getUpdatedAt())
                .build();
    }

    public static SalaryConfigResponse fromUnconfiguredInventory(Inventory inventory) {
        return SalaryConfigResponse.builder()
                .id(null)
                .inventoryId(inventory.getId())
                .containerType(inventory.getContainerType())
                .defaultMinPrice(inventory.getDefaultMinPrice())
                .commissionPerUnit(0.0)
                .milestoneBonusThreshold(null)
                .milestoneBonusAmount(null)
                .updatedAt(inventory.getUpdatedAt())
                .build();
    }
}
