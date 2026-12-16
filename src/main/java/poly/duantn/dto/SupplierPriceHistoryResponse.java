package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.SupplierPriceHistory;
import poly.duantn.entity.enums.SupplierPriceSource;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Lịch sử giá NCC theo loại bình / loại gas.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierPriceHistoryResponse {

    private UUID id;
    private UUID supplierId;
    private String supplierName;
    private UUID inventoryId;
    private String containerType;
    private String gasTypeName;
    private Double oldUnitPrice;
    private Double newUnitPrice;
    private SupplierPriceSource source;
    private String sourceLabel;
    private UUID purchaseOrderId;
    private String purchaseOrderCode;
    private UUID performedById;
    private String performedByUsername;
    private String performedByName;
    private String note;
    private LocalDateTime createdAt;

    public static SupplierPriceHistoryResponse fromEntity(SupplierPriceHistory entity) {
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
        String containerType = null;
        try {
            if (entity.getInventory() != null) {
                inventoryId = entity.getInventory().getId();
                containerType = entity.getInventory().getContainerType();
            }
        } catch (Exception ignored) {
        }

        UUID poId = null;
        String poCode = null;
        try {
            if (entity.getPurchaseOrder() != null) {
                poId = entity.getPurchaseOrder().getId();
                poCode = entity.getPurchaseOrder().getOrderCode();
            }
        } catch (Exception ignored) {
        }

        UUID performedById = null;
        String performedByUsername = null;
        String performedByName = null;
        try {
            if (entity.getPerformedBy() != null) {
                performedById = entity.getPerformedBy().getId();
                performedByUsername = entity.getPerformedBy().getUsername();
                performedByName = entity.getPerformedBy().getName();
            }
        } catch (Exception ignored) {
        }

        return SupplierPriceHistoryResponse.builder()
                .id(entity.getId())
                .supplierId(supplierId)
                .supplierName(supplierName)
                .inventoryId(inventoryId)
                .containerType(containerType)
                .gasTypeName(entity.getGasTypeName() != null ? entity.getGasTypeName() : containerType)
                .oldUnitPrice(entity.getOldUnitPrice())
                .newUnitPrice(entity.getNewUnitPrice())
                .source(entity.getSource())
                .sourceLabel(entity.getSource() != null ? entity.getSource().getLabel() : null)
                .purchaseOrderId(poId)
                .purchaseOrderCode(poCode)
                .performedById(performedById)
                .performedByUsername(performedByUsername)
                .performedByName(performedByName)
                .note(entity.getNote())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
