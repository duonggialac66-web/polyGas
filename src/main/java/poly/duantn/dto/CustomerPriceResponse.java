package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.CustomerPriceEntity;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO trả về thông tin bảng giá riêng của khách hàng theo loại bình gas
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerPriceResponse {

    private UUID id;
    private UUID customerId;
    private String customerName;
    private String customerTier;
    private UUID inventoryId;
    private String containerType;
    private Double defaultMinPrice;
    private Double currentPrice;
    private Double previousPrice;
    private LocalDateTime updatedAt;

    public static CustomerPriceResponse fromEntity(CustomerPriceEntity entity) {
        if (entity == null) {
            return null;
        }
        UUID customerId = null;
        String customerName = null;
        String customerTier = null;
        try {
            if (entity.getCustomer() != null) {
                customerId = entity.getCustomer().getId();
                customerName = entity.getCustomer().getName();
                customerTier = entity.getCustomer().getCustomerTier();
            }
        } catch (Exception ignored) {
        }

        UUID inventoryId = null;
        String containerType = null;
        Double defaultMinPrice = null;
        try {
            if (entity.getInventory() != null) {
                inventoryId = entity.getInventory().getId();
                containerType = entity.getInventory().getContainerType();
                defaultMinPrice = entity.getInventory().getDefaultMinPrice();
            }
        } catch (Exception ignored) {
        }

        return CustomerPriceResponse.builder()
                .id(entity.getId())
                .customerId(customerId)
                .customerName(customerName)
                .customerTier(customerTier)
                .inventoryId(inventoryId)
                .containerType(containerType)
                .defaultMinPrice(defaultMinPrice)
                .currentPrice(entity.getCurrentPrice())
                .previousPrice(entity.getPreviousPrice())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
