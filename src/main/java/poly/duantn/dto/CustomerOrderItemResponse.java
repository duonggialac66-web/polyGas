package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.CustomerOrderItemEntity;

import java.util.UUID;

/**
 * DTO trả về thông tin chi tiết mặt hàng trong đơn đặt gas
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderItemResponse {

    private UUID id;
    private UUID inventoryId;
    private String containerType;
    private Integer quantity;
    private Double unitPrice;
    private Double subtotal;

    public static CustomerOrderItemResponse fromEntity(CustomerOrderItemEntity item) {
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

        return CustomerOrderItemResponse.builder()
                .id(item.getId())
                .inventoryId(inventoryId)
                .containerType(containerType)
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }
}
