package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.Inventory;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO hiển thị sản phẩm bình gas trên Public Catalog cho khách hàng đặt online
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PublicCatalogItemResponse {

    private UUID inventoryId;
    private String containerType;
    private Integer availableFullQuantity;
    private Boolean inStock;
    private Double defaultMinPrice;
    private Double customerPrice;
    private Double effectivePrice;
    private String description;
    private String imageUrl;
    private LocalDateTime updatedAt;

    public static PublicCatalogItemResponse fromEntity(Inventory inventory, Double customPrice) {
        if (inventory == null) {
            return null;
        }
        int fullQty = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
        double defaultPrice = inventory.getDefaultMinPrice() != null ? inventory.getDefaultMinPrice() : 0.0;
        double resolvedPrice = customPrice != null ? customPrice : defaultPrice;

        return PublicCatalogItemResponse.builder()
                .inventoryId(inventory.getId())
                .containerType(inventory.getContainerType())
                .availableFullQuantity(fullQty)
                .inStock(fullQty > 0)
                .defaultMinPrice(defaultPrice)
                .customerPrice(customPrice)
                .effectivePrice(resolvedPrice)
                .description(inventory.getDescription())
                .imageUrl(inventory.getImageUrl())
                .updatedAt(inventory.getUpdatedAt())
                .build();
    }
}
