package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Phase 5 - P5-1: Chi tiết hóa đơn nhà cung cấp.
 * Bảng: chi_tiet_hoa_don_ncc
 */
@Entity
@Table(
        name = "chi_tiet_hoa_don_ncc",
        indexes = {
                @Index(name = "IX_ChiTietHoaDonNcc_HoaDon", columnList = "hoa_don_id"),
                @Index(name = "IX_ChiTietHoaDonNcc_TonKho", columnList = "ton_kho_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierInvoiceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hoa_don_id", nullable = false)
    private SupplierInvoice supplierInvoice;

    /**
     * Loại bình tương ứng trên hóa đơn. Null với dòng nhập tay (phí, chiết khấu...).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    @Column(name = "mo_ta", length = 255, columnDefinition = "NVARCHAR(255)")
    private String description;

    @Column(name = "so_luong", nullable = false)
    @Builder.Default
    private Integer quantity = 0;

    @Column(name = "don_gia", nullable = false)
    @Builder.Default
    private Double unitPrice = 0.0;

    /**
     * Thuế suất VAT theo phần trăm (ví dụ 10 = 10%).
     */
    @Column(name = "thue_suat", nullable = false)
    @Builder.Default
    private Double vatRate = 0.0;

    @Column(name = "tien_truoc_thue", nullable = false)
    @Builder.Default
    private Double lineSubtotal = 0.0;

    @Column(name = "tien_thue", nullable = false)
    @Builder.Default
    private Double lineVatAmount = 0.0;

    @Column(name = "thanh_tien", nullable = false)
    @Builder.Default
    private Double lineTotal = 0.0;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    public void recalculate() {
        double subtotal = (quantity != null ? quantity : 0) * (unitPrice != null ? unitPrice : 0.0);
        double vat = subtotal * (vatRate != null ? vatRate : 0.0) / 100.0;
        this.lineSubtotal = round(subtotal);
        this.lineVatAmount = round(vat);
        this.lineTotal = round(this.lineSubtotal + this.lineVatAmount);
    }

    @PrePersist
    @PreUpdate
    protected void onCreate() {
        if (this.quantity == null) {
            this.quantity = 0;
        }
        if (this.unitPrice == null) {
            this.unitPrice = 0.0;
        }
        if (this.vatRate == null) {
            this.vatRate = 0.0;
        }
        recalculate();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
