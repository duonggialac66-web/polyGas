package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.Inventory;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response payload thông tin tồn kho và cấu hình loại bình gas
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryResponse {

    private UUID id;
    private String containerType;
    private Integer fullQuantity;
    private Integer emptyQuantity;
    private Integer warningThreshold;
    private Double defaultMinPrice;
    private String description;
    private String imageUrl;
    private boolean lowStock;
    private LocalDateTime updatedAt;

    public static InventoryResponse fromEntity(Inventory inventory) {
        if (inventory == null) return null;
        int full = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
        int threshold = inventory.getWarningThreshold() != null ? inventory.getWarningThreshold() : 0;
        return InventoryResponse.builder()
                .id(inventory.getId())
                .containerType(inventory.getContainerType())
                .fullQuantity(full)
                .emptyQuantity(inventory.getEmptyQuantity())
                .warningThreshold(threshold)
                .defaultMinPrice(inventory.getDefaultMinPrice())
                .description(inventory.getDescription())
                .imageUrl(inventory.getImageUrl())
                .lowStock(full <= threshold)
                .updatedAt(inventory.getUpdatedAt())
                .build();
    }
}
