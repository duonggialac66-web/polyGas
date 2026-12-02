package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Entity bảng customer_order_items: Chi tiết mặt hàng bình gas trong đơn đặt của khách hàng
 */
@Entity
@Table(name = "customer_order_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"customerOrder"})
@EqualsAndHashCode(exclude = {"customerOrder"})
public class CustomerOrderItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_order_id", nullable = false)
    private CustomerOrderEntity customerOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false)
    @Builder.Default
    private Double unitPrice = 0.0;

    @Column(name = "subtotal", nullable = false)
    @Builder.Default
    private Double subtotal = 0.0;

    /**
     * Tính thành tiền dòng sản phẩm = quantity * unitPrice
     */
    public void calculateSubtotal() {
        int qty = this.quantity != null ? this.quantity : 0;
        double price = this.unitPrice != null ? this.unitPrice : 0.0;
        this.subtotal = qty * price;
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        if (this.unitPrice == null) {
            this.unitPrice = 0.0;
        }
        calculateSubtotal();
    }
}
