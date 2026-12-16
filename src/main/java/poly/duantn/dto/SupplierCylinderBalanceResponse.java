package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.SupplierCylinderBalance;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Số dư nợ vỏ bình với NCC theo từng loại bình.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierCylinderBalanceResponse {

    private UUID id;
    private UUID supplierId;
    private String supplierName;
    private UUID inventoryId;
    private String containerType;
    private Integer owedQty;
    private LocalDateTime updatedAt;

    public static SupplierCylinderBalanceResponse fromEntity(SupplierCylinderBalance entity) {
        if (entity == null) {
            return null;
        }
        UUID supplierId = null;
        String supplierName = null;
        try {
            if (entity.getSupplier() != null) {
                supplierId = entity.getSupplier().getId();
                supplierName = entity.getSupplier().getName();
            }
        } catch (Exception ignored) {
        }
        UUID inventoryId = null;
        try {
            if (entity.getInventory() != null) {
                inventoryId = entity.getInventory().getId();
            }
        } catch (Exception ignored) {
        }

        return SupplierCylinderBalanceResponse.builder()
                .id(entity.getId())
                .supplierId(supplierId)
                .supplierName(supplierName)
                .inventoryId(inventoryId)
                .containerType(entity.getContainerType())
                .owedQty(entity.getOwedQty() != null ? entity.getOwedQty() : 0)
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
