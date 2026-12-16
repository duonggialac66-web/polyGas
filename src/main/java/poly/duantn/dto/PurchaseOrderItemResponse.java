package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.PurchaseOrderItem;

import java.util.UUID;

/**
 * DTO trả về chi tiết mặt hàng trong đơn đặt hàng NCC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderItemResponse {

    private UUID id;
    private String gasTypeName;
    private UUID inventoryId;
    private String containerType;
    private Integer quantity;
    private Integer emptyExchangedQty;
    private Integer emptyOwedQty;
    /** Giá ban đầu khi lập đơn (snapshot trước khi NCC báo giá lại) */
    private Double originalUnitPrice;
    private Double unitPrice;
    private Double subtotal;

    public static PurchaseOrderItemResponse fromEntity(PurchaseOrderItem item) {
        if (item == null) {
            return null;
        }
        UUID inventoryId = null;
        String containerType = null;
        try {
            if (item.getInventory() != null) {
                inventoryId = item.getInventory().getId();
                containerType = item.getInventory().getContainerType();
            }
        } catch (Exception ignored) {
        }

        return PurchaseOrderItemResponse.builder()
                .id(item.getId())
                .gasTypeName(item.getGasTypeName())
                .inventoryId(inventoryId)
                .containerType(containerType != null ? containerType : item.getGasTypeName())
                .quantity(item.getQuantity())
                .emptyExchangedQty(item.getEmptyExchangedQty())
                .emptyOwedQty(item.getEmptyOwedQty())
                .originalUnitPrice(item.getOriginalUnitPrice() != null
                        ? item.getOriginalUnitPrice() : item.getUnitPrice())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }
}
