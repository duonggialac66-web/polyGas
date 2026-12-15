package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.Inventory;
import poly.duantn.security.SensitiveDataMasker;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO dữ liệu trả về thông tin tồn kho kèm cờ cảnh báo hết hàng & cấu hình giá tham khảo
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
    private Double costPrice;
    private Integer warningThreshold;
    private Double defaultMinPrice;
    private String description;
    private String imageUrl;
    private Boolean isWarning;
    private LocalDateTime updatedAt;

    public static InventoryResponse fromEntity(Inventory inventory) {
        if (inventory == null) {
            return null;
        }
        int full = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
        int threshold = inventory.getWarningThreshold() != null ? inventory.getWarningThreshold() : 0;
        return InventoryResponse.builder()
                .id(inventory.getId())
                .containerType(inventory.getContainerType())
                .fullQuantity(full)
                .emptyQuantity(inventory.getEmptyQuantity())
                .costPrice(SensitiveDataMasker.maskCost(inventory.getCostPrice()))
                .warningThreshold(threshold)
                .defaultMinPrice(inventory.getDefaultMinPrice())
                .description(inventory.getDescription())
                .imageUrl(inventory.getImageUrl())
                .isWarning(full <= threshold)
                .updatedAt(inventory.getUpdatedAt())
                .build();
    }
}
