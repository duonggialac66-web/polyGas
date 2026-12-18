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
    /** PO có cho phép ghi nợ vỏ NCC hay không */
    private Boolean allowEmptyDebt;
    private UUID supplierId;
    private String supplierName;

    private UUID receivedById;
    private String receivedByUsername;
    private UUID confirmedById;
    private String confirmedByUsername;
    private UUID inspectedById;
    private String inspectedByUsername;
    private String inspectedByName;
    private LocalDateTime inspectedAt;

    /** Đợt giao NCC tương ứng (nếu GRN được tạo từ đợt giao) */
    private UUID deliveryId;
    private Integer deliveryBatchNo;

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
    private int totalWrongTypeQuantity;
    private int totalShortQuantity;
    private int totalExtraQuantity;
    private int totalReturnedQuantity;
    private int totalEmptyExchangedQuantity;
    private int totalEmptyOwedQuantity;
    private double totalEmptyPurchaseAmount;
    private double totalGoodAmount;
    private boolean hasDiscrepancy;
    private boolean hasShortage;

    public static GoodsReceiptResponse fromEntity(GoodsReceiptNote note) {
        if (note == null) {
            return null;
        }
        List<GoodsReceiptItemResponse> items = note.getItems() == null
                ? List.of()
                : note.getItems().stream().map(GoodsReceiptItemResponse::fromEntity).toList();

        int ordered = 0, actual = 0, good = 0, damaged = 0, wrongType = 0, shortQty = 0, extra = 0, returned = 0;
        int emptyExchanged = 0, emptyOwed = 0;
        double goodAmount = 0.0;
        double emptyPurchaseAmount = 0.0;
        if (note.getItems() != null) {
            for (GoodsReceiptItem item : note.getItems()) {
                GoodsReceiptItemResponse mapped = GoodsReceiptItemResponse.fromEntity(item);
                ordered += mapped.getOrderedQuantity();
                actual += mapped.getActualQuantity();
                good += mapped.getGoodQuantity();
                damaged += mapped.getDamagedQuantity();
                wrongType += mapped.getWrongTypeQuantity();
                shortQty += mapped.getShortQuantity();
                extra += mapped.getExtraQuantity();
                returned += mapped.getReturnedQuantity();
                emptyExchanged += mapped.getEmptyExchangedQuantity();
                emptyOwed += mapped.getEmptyOwedQuantity();
                emptyPurchaseAmount += mapped.getEmptyPurchaseAmount() != null ? mapped.getEmptyPurchaseAmount() : 0.0;
                goodAmount += mapped.getGoodAmount();
            }
        }

        UUID inspectedById = null;
        String inspectedByUsername = null;
        String inspectedByName = null;
        try {
            if (note.getInspectedBy() != null) {
                inspectedById = note.getInspectedBy().getId();
                inspectedByUsername = note.getInspectedBy().getUsername();
                inspectedByName = note.getInspectedBy().getName();
            }
        } catch (Exception ignored) {
        }

        UUID deliveryId = null;
        Integer deliveryBatchNo = null;
        try {
            if (note.getDelivery() != null) {
                deliveryId = note.getDelivery().getId();
                deliveryBatchNo = note.getDelivery().getBatchNo();
            }
        } catch (Exception ignored) {
        }

        return GoodsReceiptResponse.builder()
                .id(note.getId())
                .receiptCode(note.getReceiptCode())
                .status(note.getStatus())
                .statusLabel(note.getStatus() != null ? note.getStatus().getLabel() : null)
                .purchaseOrderId(note.getPurchaseOrder() != null ? note.getPurchaseOrder().getId() : null)
                .purchaseOrderCode(note.getPurchaseOrder() != null ? note.getPurchaseOrder().getOrderCode() : null)
                .allowEmptyDebt(note.getPurchaseOrder() != null ? note.getPurchaseOrder().getAllowEmptyDebt() : null)
                .supplierId(note.getSupplier() != null ? note.getSupplier().getId() : null)
                .supplierName(note.getSupplier() != null ? note.getSupplier().getName() : null)
                .receivedById(note.getReceivedBy() != null ? note.getReceivedBy().getId() : null)
                .receivedByUsername(note.getReceivedBy() != null ? note.getReceivedBy().getUsername() : null)
                .confirmedById(note.getConfirmedBy() != null ? note.getConfirmedBy().getId() : null)
                .confirmedByUsername(note.getConfirmedBy() != null ? note.getConfirmedBy().getUsername() : null)
                .inspectedById(inspectedById)
                .inspectedByUsername(inspectedByUsername)
                .inspectedByName(inspectedByName)
                .inspectedAt(note.getInspectedAt())
                .deliveryId(deliveryId)
                .deliveryBatchNo(deliveryBatchNo)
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
                .totalWrongTypeQuantity(wrongType)
                .totalShortQuantity(shortQty)
                .totalExtraQuantity(extra)
                .totalReturnedQuantity(returned)
                .totalEmptyExchangedQuantity(emptyExchanged)
                .totalEmptyOwedQuantity(emptyOwed)
                .totalEmptyPurchaseAmount(Math.round(emptyPurchaseAmount * 100.0) / 100.0)
                .totalGoodAmount(goodAmount)
                .hasDiscrepancy(shortQty > 0 || extra > 0 || damaged > 0 || wrongType > 0 || returned > 0)
                .hasShortage(shortQty > 0)
                .build();
    }
}
