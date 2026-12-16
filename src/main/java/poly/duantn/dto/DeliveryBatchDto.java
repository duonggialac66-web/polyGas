package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.PurchaseOrderDelivery;
import poly.duantn.entity.PurchaseOrderDeliveryItem;
import poly.duantn.entity.enums.DeliveryBatchStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Đợt giao hàng do NCC xác nhận cho đơn đặt hàng (chia đợt).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryBatchDto {

    private UUID id;
    private Integer batchNo;
    private LocalDate expectedDate;
    private DeliveryBatchStatus status;
    private String statusLabel;
    private String notes;
    private LocalDateTime createdAt;
    private List<DeliveryItemDto> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryItemDto {
        private UUID id;
        private UUID inventoryId;
        private String containerType;
        private String gasTypeName;
        private Integer quantity;
    }

    public static DeliveryBatchDto fromEntity(PurchaseOrderDelivery delivery) {
        if (delivery == null) {
            return null;
        }
        List<DeliveryItemDto> itemDtos = Collections.emptyList();
        try {
            if (delivery.getItems() != null) {
                itemDtos = delivery.getItems().stream()
                        .map(DeliveryBatchDto::mapItem)
                        .collect(Collectors.toList());
            }
        } catch (Exception ignored) {
        }

        return DeliveryBatchDto.builder()
                .id(delivery.getId())
                .batchNo(delivery.getBatchNo())
                .expectedDate(delivery.getExpectedDate())
                .status(delivery.getStatus())
                .statusLabel(delivery.getStatus() != null ? delivery.getStatus().getLabel() : null)
                .notes(delivery.getNotes())
                .createdAt(delivery.getCreatedAt())
                .items(itemDtos)
                .build();
    }

    private static DeliveryItemDto mapItem(PurchaseOrderDeliveryItem item) {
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
        return DeliveryItemDto.builder()
                .id(item.getId())
                .inventoryId(inventoryId)
                .containerType(containerType)
                .gasTypeName(item.getGasTypeName() != null ? item.getGasTypeName() : containerType)
                .quantity(item.getQuantity())
                .build();
    }
}
