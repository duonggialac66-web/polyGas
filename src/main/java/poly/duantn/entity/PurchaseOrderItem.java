package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Entity bảng purchase_order_items: Chi tiết mặt hàng nhập & đổi/nợ vỏ bình với NCC
 */
@Entity
@Table(name = "purchase_order_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"purchaseOrder"})
@EqualsAndHashCode(exclude = {"purchaseOrder"})
public class PurchaseOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "empty_exchanged_qty", nullable = false)
    @Builder.Default
    private Integer emptyExchangedQty = 0;

    @Column(name = "empty_owed_qty", nullable = false)
    @Builder.Default
    private Integer emptyOwedQty = 0;

    @Column(name = "unit_price", nullable = false)
    @Builder.Default
    private Double unitPrice = 0.0;

    @Column(name = "subtotal", nullable = false)
    @Builder.Default
    private Double subtotal = 0.0;

    /**
     * Tự động tính thành tiền dòng nhập = quantity * unitPrice
     */
    public void calculateSubtotal() {
        int qty = this.quantity != null ? this.quantity : 0;
        double price = this.unitPrice != null ? this.unitPrice : 0.0;
        this.subtotal = qty * price;
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        if (this.emptyExchangedQty == null) {
            this.emptyExchangedQty = 0;
        }
        if (this.emptyOwedQty == null) {
            this.emptyOwedQty = 0;
        }
        if (this.unitPrice == null) {
            this.unitPrice = 0.0;
        }
        calculateSubtotal();
    }
}
