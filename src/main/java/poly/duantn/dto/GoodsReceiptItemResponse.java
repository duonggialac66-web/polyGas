package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.GoodsReceiptItem;

import java.util.UUID;

/**
 * Phase 2 - P2-4: Một dòng chi tiết phiếu nhận hàng.
 * Các trường thiếu/thừa được tính từ ordered - actual để phản ánh đúng chênh lệch.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoodsReceiptItemResponse {

    private UUID id;
    private UUID inventoryId;
    private String containerType;
    private Integer orderedQuantity;
    private Integer actualQuantity;
    private Integer goodQuantity;
    private Integer damagedQuantity;
    private Integer wrongTypeQuantity;
    private Integer shortQuantity;
    private Integer extraQuantity;
    private Integer returnedQuantity;
    private Integer emptyExchangedQuantity;
    private Integer emptyOwedQuantity;
    private Double unitPrice;
    private Double goodAmount;
    private String note;
    /** Lý do NCC giao thiếu (nếu có) */
    private String shortageReason;

    public static GoodsReceiptItemResponse fromEntity(GoodsReceiptItem item) {
        if (item == null) {
            return null;
        }
        int ordered = item.getOrderedQuantity() != null ? item.getOrderedQuantity() : 0;
        int actual = item.getActualQuantity() != null ? item.getActualQuantity() : 0;
        int good = item.getGoodQuantity() != null ? item.getGoodQuantity() : 0;
        double unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;

        return GoodsReceiptItemResponse.builder()
                .id(item.getId())
                .inventoryId(item.getInventory() != null ? item.getInventory().getId() : null)
                .containerType(item.getInventory() != null ? item.getInventory().getContainerType() : null)
                .orderedQuantity(ordered)
                .actualQuantity(actual)
                .goodQuantity(good)
                .damagedQuantity(item.getDamagedQuantity() != null ? item.getDamagedQuantity() : 0)
                .wrongTypeQuantity(item.getWrongTypeQuantity() != null ? item.getWrongTypeQuantity() : 0)
                .shortQuantity(Math.max(ordered - actual, 0))
                .extraQuantity(Math.max(actual - ordered, 0))
                .returnedQuantity(item.getReturnedQuantity() != null ? item.getReturnedQuantity() : 0)
                .emptyExchangedQuantity(item.getEmptyExchangedQuantity() != null ? item.getEmptyExchangedQuantity() : 0)
                .emptyOwedQuantity(item.getEmptyOwedQuantity() != null ? item.getEmptyOwedQuantity() : 0)
                .unitPrice(unitPrice)
                .goodAmount(good * unitPrice)
                .note(item.getNote())
                .shortageReason(item.getShortageReason())
                .build();
    }
}
