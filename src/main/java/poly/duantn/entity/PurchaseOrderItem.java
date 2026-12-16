package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Entity bảng chi_tiet_don_nhap: Chi tiết mặt hàng nhập & đổi/nợ vỏ bình với NCC
 */
@Entity
@Table(name = "chi_tiet_don_nhap")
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
    @JoinColumn(name = "don_nhap_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    /** Tên loại gas đặt hàng (từ danh sách NCC cung cấp) */
    @Column(name = "ten_loai_gas", length = 100, columnDefinition = "NVARCHAR(100)")
    private String gasTypeName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    @Column(name = "so_luong", nullable = false)
    private Integer quantity;

    @Column(name = "vo_doi_tra", nullable = false)
    @Builder.Default
    private Integer emptyExchangedQty = 0;

    @Column(name = "vo_no", nullable = false)
    @Builder.Default
    private Integer emptyOwedQty = 0;

    @Column(name = "don_gia_ban_dau")
    private Double originalUnitPrice;

    @Column(name = "don_gia", nullable = false)
    @Builder.Default
    private Double unitPrice = 0.0;

    @Column(name = "thanh_tien", nullable = false)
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
        if (this.originalUnitPrice == null) {
            this.originalUnitPrice = this.unitPrice;
        }
        calculateSubtotal();
    }
}
