package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.StockTransaction;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Một dòng nhật ký kho trả về cho màn hình tra cứu
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockTransactionResponse {

    private UUID id;
    private UUID inventoryId;
    private String containerType;
    private UUID supplierId;
    private String supplierName;
    private StockTransactionType transactionType;
    private String transactionTypeLabel;
    private StockQuantityType quantityType;
    private String quantityTypeLabel;
    private Integer quantityChange;
    private Integer quantityBefore;
    private Integer quantityAfter;
    private String referenceId;
    private String performedByUsername;
    private String performedByName;
    private String notes;
    private LocalDateTime createdAt;

    public static StockTransactionResponse fromEntity(StockTransaction txn) {
        if (txn == null) return null;

        // Dữ liệu cũ chưa phân biệt chiều tồn kho: mặc định coi là bình đầy
        StockQuantityType quantityType = txn.getQuantityType() != null
                ? txn.getQuantityType()
                : StockQuantityType.FULL;

        return StockTransactionResponse.builder()
                .id(txn.getId())
                .inventoryId(txn.getInventory() != null ? txn.getInventory().getId() : null)
                .containerType(txn.getInventory() != null ? txn.getInventory().getContainerType() : null)
                .supplierId(txn.getSupplier() != null ? txn.getSupplier().getId() : null)
                .supplierName(txn.getSupplier() != null ? txn.getSupplier().getName() : null)
                .transactionType(txn.getTransactionType())
                .transactionTypeLabel(txn.getTransactionType() != null ? txn.getTransactionType().getLabel() : null)
                .quantityType(quantityType)
                .quantityTypeLabel(quantityType.getLabel())
                .quantityChange(txn.getQuantityChange())
                .quantityBefore(txn.getQuantityBefore())
                .quantityAfter(txn.getQuantityAfter())
                .referenceId(txn.getReferenceId())
                .performedByUsername(txn.getPerformedBy() != null ? txn.getPerformedBy().getUsername() : null)
                .performedByName(txn.getPerformedBy() != null ? txn.getPerformedBy().getName() : null)
                .notes(txn.getNotes())
                .createdAt(txn.getCreatedAt())
                .build();
    }
}
