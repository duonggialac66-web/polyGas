package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.GoodsReceiptItem;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.enums.GoodsReceiptStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Phase 2 - P2-4: DTO phiếu nhận hàng (GRN), map thủ công từ entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoodsReceiptResponse {

    private UUID id;
    private String receiptCode;
    private GoodsReceiptStatus status;
    private String statusLabel;

    private UUID purchaseOrderId;
    private String purchaseOrderCode;
    private UUID supplierId;
    private String supplierName;

    private UUID receivedById;
    private String receivedByUsername;
    private UUID confirmedById;
    private String confirmedByUsername;

    private LocalDate receivedAt;
    private LocalDateTime confirmedAt;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<GoodsReceiptItemResponse> items;
    private int totalItems;
    private int totalOrderedQuantity;
    private int totalActualQuantity;
    private int totalGoodQuantity;
    private int totalDamagedQuantity;
    private int totalShortQuantity;
    private int totalExtraQuantity;
    private int totalReturnedQuantity;
    private double totalGoodAmount;
    private boolean hasDiscrepancy;

    public static GoodsReceiptResponse fromEntity(GoodsReceiptNote note) {
        if (note == null) {
            return null;
        }
        List<GoodsReceiptItemResponse> items = note.getItems() == null
                ? List.of()
                : note.getItems().stream().map(GoodsReceiptItemResponse::fromEntity).toList();

        int ordered = 0, actual = 0, good = 0, damaged = 0, shortQty = 0, extra = 0, returned = 0;
        double goodAmount = 0.0;
        if (note.getItems() != null) {
            for (GoodsReceiptItem item : note.getItems()) {
                GoodsReceiptItemResponse mapped = GoodsReceiptItemResponse.fromEntity(item);
                ordered += mapped.getOrderedQuantity();
                actual += mapped.getActualQuantity();
                good += mapped.getGoodQuantity();
                damaged += mapped.getDamagedQuantity();
                shortQty += mapped.getShortQuantity();
                extra += mapped.getExtraQuantity();
                returned += mapped.getReturnedQuantity();
                goodAmount += mapped.getGoodAmount();
            }
        }

        return GoodsReceiptResponse.builder()
                .id(note.getId())
                .receiptCode(note.getReceiptCode())
                .status(note.getStatus())
                .statusLabel(note.getStatus() != null ? note.getStatus().getLabel() : null)
                .purchaseOrderId(note.getPurchaseOrder() != null ? note.getPurchaseOrder().getId() : null)
                .purchaseOrderCode(note.getPurchaseOrder() != null ? note.getPurchaseOrder().getOrderCode() : null)
                .supplierId(note.getSupplier() != null ? note.getSupplier().getId() : null)
                .supplierName(note.getSupplier() != null ? note.getSupplier().getName() : null)
                .receivedById(note.getReceivedBy() != null ? note.getReceivedBy().getId() : null)
                .receivedByUsername(note.getReceivedBy() != null ? note.getReceivedBy().getUsername() : null)
                .confirmedById(note.getConfirmedBy() != null ? note.getConfirmedBy().getId() : null)
                .confirmedByUsername(note.getConfirmedBy() != null ? note.getConfirmedBy().getUsername() : null)
                .receivedAt(note.getReceivedAt())
                .confirmedAt(note.getConfirmedAt())
                .note(note.getNote())
                .createdAt(note.getCreatedAt())
                .updatedAt(note.getUpdatedAt())
                .items(items)
                .totalItems(items.size())
                .totalOrderedQuantity(ordered)
                .totalActualQuantity(actual)
                .totalGoodQuantity(good)
                .totalDamagedQuantity(damaged)
                .totalShortQuantity(shortQty)
                .totalExtraQuantity(extra)
                .totalReturnedQuantity(returned)
                .totalGoodAmount(goodAmount)
                .hasDiscrepancy(shortQty > 0 || extra > 0 || damaged > 0 || returned > 0)
                .build();
    }
}
