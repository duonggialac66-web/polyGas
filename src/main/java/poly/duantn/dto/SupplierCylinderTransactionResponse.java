package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.SupplierCylinderTransaction;
import poly.duantn.entity.enums.SupplierCylinderTransactionType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Một dòng trong sổ công nợ vỏ NCC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierCylinderTransactionResponse {

    private UUID id;
    private UUID supplierId;
    private String supplierName;
    private UUID inventoryId;
    private String containerType;
    private SupplierCylinderTransactionType transactionType;
    private String transactionTypeLabel;
    private Integer quantityChange;
    private Integer balanceAfter;
    private UUID purchaseOrderId;
    private String purchaseOrderCode;
    private String performedByUsername;
    private String performedByName;
    private String notes;
    private LocalDateTime createdAt;

    public static SupplierCylinderTransactionResponse fromEntity(SupplierCylinderTransaction txn) {
        if (txn == null) return null;

        String orderCode = null;
        if (txn.getPurchaseOrder() != null) {
            orderCode = txn.getPurchaseOrder().getOrderCode();
        }

        return SupplierCylinderTransactionResponse.builder()
                .id(txn.getId())
                .supplierId(txn.getSupplier() != null ? txn.getSupplier().getId() : null)
                .supplierName(txn.getSupplier() != null ? txn.getSupplier().getName() : null)
                .inventoryId(txn.getInventory() != null ? txn.getInventory().getId() : null)
                .containerType(txn.getInventory() != null ? txn.getInventory().getContainerType() : null)
                .transactionType(txn.getTransactionType())
                .transactionTypeLabel(txn.getTransactionType() != null ? txn.getTransactionType().getLabel() : null)
                .quantityChange(txn.getQuantityChange())
                .balanceAfter(txn.getBalanceAfter())
                .purchaseOrderId(txn.getPurchaseOrder() != null ? txn.getPurchaseOrder().getId() : null)
                .purchaseOrderCode(orderCode)
                .performedByUsername(txn.getPerformedBy() != null ? txn.getPerformedBy().getUsername() : null)
                .performedByName(txn.getPerformedBy() != null ? txn.getPerformedBy().getName() : null)
                .notes(txn.getNotes())
                .createdAt(txn.getCreatedAt())
                .build();
    }
}
