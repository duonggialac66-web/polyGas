package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.SupplierInvoiceItem;

import java.util.UUID;

/**
 * Phase 5 - P5-3: Dòng chi tiết hóa đơn NCC.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierInvoiceItemResponse {

    private UUID id;
    private UUID inventoryId;
    private String containerType;
    private String description;
    private Integer quantity;
    private Double unitPrice;
    private Double vatRate;
    private Double lineSubtotal;
    private Double lineVatAmount;
    private Double lineTotal;
    private String note;

    public static SupplierInvoiceItemResponse fromEntity(SupplierInvoiceItem item) {
        if (item == null) {
            return null;
        }
        return SupplierInvoiceItemResponse.builder()
                .id(item.getId())
                .inventoryId(item.getInventory() != null ? item.getInventory().getId() : null)
                .containerType(item.getInventory() != null ? item.getInventory().getContainerType() : null)
                .description(item.getDescription())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .vatRate(item.getVatRate())
                .lineSubtotal(item.getLineSubtotal())
                .lineVatAmount(item.getLineVatAmount())
                .lineTotal(item.getLineTotal())
                .note(item.getNote())
                .build();
    }
}
