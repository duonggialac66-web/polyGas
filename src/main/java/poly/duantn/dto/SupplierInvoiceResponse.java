package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.enums.SupplierInvoiceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Phase 5 - P5-3: DTO hóa đơn nhà cung cấp, map thủ công từ entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierInvoiceResponse {

    private UUID id;
    private String invoiceNumber;
    private LocalDate invoiceDate;
    private SupplierInvoiceStatus status;
    private String statusLabel;
    private boolean payable;

    private UUID supplierId;
    private String supplierName;

    private UUID goodsReceiptId;
    private String goodsReceiptCode;
    private UUID emptyShellPurchaseId;
    private String emptyShellPurchaseCode;
    private UUID purchaseOrderId;
    private String purchaseOrderCode;

    private Double subtotal;
    private Double vatAmount;
    private Double totalAmount;

    private String note;
    private UUID recordedById;
    private String recordedByUsername;
    private LocalDateTime recordedAt;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<SupplierInvoiceItemResponse> items;
    private int totalItems;
    private int totalQuantity;

    public static SupplierInvoiceResponse fromEntity(SupplierInvoice invoice) {
        if (invoice == null) {
            return null;
        }
        List<SupplierInvoiceItemResponse> items = invoice.getItems() == null
                ? List.of()
                : invoice.getItems().stream().map(SupplierInvoiceItemResponse::fromEntity).toList();
        int totalQuantity = items.stream()
                .mapToInt(item -> item.getQuantity() != null ? item.getQuantity() : 0)
                .sum();

        return SupplierInvoiceResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .invoiceDate(invoice.getInvoiceDate())
                .status(invoice.getStatus())
                .statusLabel(invoice.getStatus() != null ? invoice.getStatus().getLabel() : null)
                .payable(invoice.getStatus() != null && invoice.getStatus().isPayable())
                .supplierId(invoice.getSupplier() != null ? invoice.getSupplier().getId() : null)
                .supplierName(invoice.getSupplier() != null ? invoice.getSupplier().getName() : null)
                .goodsReceiptId(invoice.getGoodsReceipt() != null ? invoice.getGoodsReceipt().getId() : null)
                .goodsReceiptCode(invoice.getGoodsReceipt() != null ? invoice.getGoodsReceipt().getReceiptCode() : null)
                .emptyShellPurchaseId(invoice.getEmptyShellPurchase() != null
                        ? invoice.getEmptyShellPurchase().getId() : null)
                .emptyShellPurchaseCode(invoice.getEmptyShellPurchase() != null
                        ? invoice.getEmptyShellPurchase().getCode() : null)
                .purchaseOrderId(invoice.getGoodsReceipt() != null
                        && invoice.getGoodsReceipt().getPurchaseOrder() != null
                        ? invoice.getGoodsReceipt().getPurchaseOrder().getId() : null)
                .purchaseOrderCode(invoice.getGoodsReceipt() != null
                        && invoice.getGoodsReceipt().getPurchaseOrder() != null
                        ? invoice.getGoodsReceipt().getPurchaseOrder().getOrderCode() : null)
                .subtotal(invoice.getSubtotal())
                .vatAmount(invoice.getVatAmount())
                .totalAmount(invoice.getTotalAmount())
                .note(invoice.getNote())
                .recordedById(invoice.getRecordedBy() != null ? invoice.getRecordedBy().getId() : null)
                .recordedByUsername(invoice.getRecordedBy() != null ? invoice.getRecordedBy().getUsername() : null)
                .recordedAt(invoice.getRecordedAt())
                .paidAt(invoice.getPaidAt())
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .items(items)
                .totalItems(items.size())
                .totalQuantity(totalQuantity)
                .build();
    }
}
