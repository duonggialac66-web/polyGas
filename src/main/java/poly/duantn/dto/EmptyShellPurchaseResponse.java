package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.EmptyShellPurchase;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.enums.SupplierInvoiceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO phiếu mua vỏ rỗng kèm thông tin hóa đơn công nợ NCC (nếu có).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmptyShellPurchaseResponse {

    private UUID id;
    private String code;
    private LocalDate purchaseDate;

    private UUID supplierId;
    private String supplierName;

    private UUID goodsReceiptId;
    private String goodsReceiptCode;

    private UUID inventoryId;
    private String containerType;

    private Integer quantity;
    private Double unitPrice;
    private Double totalAmount;
    private Double paidAmount;
    private Double debtAmount;

    private String note;
    private UUID createdById;
    private String createdByUsername;
    private LocalDateTime createdAt;

    private UUID payableInvoiceId;
    private String payableInvoiceNumber;
    private SupplierInvoiceStatus payableInvoiceStatus;

    public static EmptyShellPurchaseResponse fromEntity(EmptyShellPurchase purchase, SupplierInvoice invoice) {
        if (purchase == null) {
            return null;
        }
        return EmptyShellPurchaseResponse.builder()
                .id(purchase.getId())
                .code(purchase.getCode())
                .purchaseDate(purchase.getPurchaseDate())
                .supplierId(purchase.getSupplier() != null ? purchase.getSupplier().getId() : null)
                .supplierName(purchase.getSupplier() != null ? purchase.getSupplier().getName() : null)
                .goodsReceiptId(purchase.getGoodsReceipt() != null ? purchase.getGoodsReceipt().getId() : null)
                .goodsReceiptCode(purchase.getGoodsReceipt() != null ? purchase.getGoodsReceipt().getReceiptCode() : null)
                .inventoryId(purchase.getInventory() != null ? purchase.getInventory().getId() : null)
                .containerType(purchase.getInventory() != null ? purchase.getInventory().getContainerType() : null)
                .quantity(purchase.getQuantity())
                .unitPrice(purchase.getUnitPrice())
                .totalAmount(purchase.getTotalAmount())
                .paidAmount(purchase.getPaidAmount())
                .debtAmount(purchase.remainingDebt())
                .note(purchase.getNote())
                .createdById(purchase.getCreatedBy() != null ? purchase.getCreatedBy().getId() : null)
                .createdByUsername(purchase.getCreatedBy() != null ? purchase.getCreatedBy().getUsername() : null)
                .createdAt(purchase.getCreatedAt())
                .payableInvoiceId(invoice != null ? invoice.getId() : null)
                .payableInvoiceNumber(invoice != null ? invoice.getInvoiceNumber() : null)
                .payableInvoiceStatus(invoice != null ? invoice.getStatus() : null)
                .build();
    }
}
