package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.SupplierItem;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplierItemResponse {

    private UUID id;
    private UUID supplierId;
    private String supplierName;
    private String supplierPhone;
    private String gasTypeName;
    private Double unitPrice;
    private Boolean isPreferred;
    private Boolean isActive;
    private String notes;
    private LocalDateTime lastPriceUpdatedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SupplierItemResponse fromEntity(SupplierItem entity) {
        return SupplierItemResponse.builder()
                .id(entity.getId())
                .supplierId(entity.getSupplier() != null ? entity.getSupplier().getId() : null)
                .supplierName(entity.getSupplier() != null ? entity.getSupplier().getName() : null)
                .supplierPhone(entity.getSupplier() != null ? entity.getSupplier().getPhone() : null)
                .gasTypeName(entity.getGasTypeName())
                .unitPrice(entity.getUnitPrice())
                .isPreferred(entity.getIsPreferred())
                .isActive(entity.getIsActive())
                .notes(entity.getNotes())
                .lastPriceUpdatedAt(entity.getLastPriceUpdatedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
