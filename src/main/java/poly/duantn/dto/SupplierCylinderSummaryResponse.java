package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierCylinderTransaction;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Tổng hợp công nợ vỏ của một NCC (dùng cho bảng đối chiếu)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierCylinderSummaryResponse {

    private UUID supplierId;
    private String supplierName;
    private String phone;
    private String contactPerson;
    private Boolean isActive;
    private Integer owedEmptyQty;
    private Long transactionCount;
    private LocalDateTime lastTransactionAt;
    private String lastTransactionLabel;
    private Integer lastQuantityChange;

    public static SupplierCylinderSummaryResponse fromEntity(
            Supplier supplier,
            SupplierCylinderTransaction lastTransaction,
            long transactionCount) {
        if (supplier == null) return null;

        return SupplierCylinderSummaryResponse.builder()
                .supplierId(supplier.getId())
                .supplierName(supplier.getName())
                .phone(supplier.getPhone())
                .contactPerson(supplier.getContactPerson())
                .isActive(supplier.getIsActive())
                .owedEmptyQty(supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0)
                .transactionCount(transactionCount)
                .lastTransactionAt(lastTransaction != null ? lastTransaction.getCreatedAt() : null)
                .lastTransactionLabel(lastTransaction != null && lastTransaction.getTransactionType() != null
                        ? lastTransaction.getTransactionType().getLabel()
                        : null)
                .lastQuantityChange(lastTransaction != null ? lastTransaction.getQuantityChange() : null)
                .build();
    }
}
