package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.SupplierInvoiceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 5 - P5-1: Hóa đơn nhà cung cấp.
 * Bảng: hoa_don_ncc
 *
 * <p>Một phiếu nhận hàng (GRN) có thể có nhiều hóa đơn. Hóa đơn đã ghi nhận
 * (RECORDED) là công nợ phải trả; thanh toán xong chuyển PAID, sai thì CANCELLED
 * chứ không xóa dữ liệu.</p>
 */
@Entity
@Table(
        name = "hoa_don_ncc",
        indexes = {
                @Index(name = "IX_HoaDonNcc_NhaCungCap", columnList = "nha_cung_cap_id"),
                @Index(name = "IX_HoaDonNcc_PhieuNhan", columnList = "phieu_nhan_id"),
                @Index(name = "IX_HoaDonNcc_PhieuMuaVo", columnList = "phieu_mua_vo_id"),
                @Index(name = "IX_HoaDonNcc_NgayHoaDon", columnList = "ngay_hoa_don"),
                @Index(name = "IX_HoaDonNcc_TrangThai", columnList = "trang_thai")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_HoaDonNcc_Ncc_SoHoaDon",
                        columnNames = {"nha_cung_cap_id", "so_hoa_don"})
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"items", "emptyShellPurchase"})
@EqualsAndHashCode(exclude = {"items", "emptyShellPurchase"})
public class SupplierInvoice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "so_hoa_don", nullable = false, length = 50, columnDefinition = "NVARCHAR(50)")
    private String invoiceNumber;

    @Column(name = "ngay_hoa_don", nullable = false)
    private LocalDate invoiceDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nha_cung_cap_id", nullable = false)
    private Supplier supplier;

    /**
     * Phiếu nhận hàng nguồn. Null với hóa đơn nhập tay.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_nhan_id")
    private GoodsReceiptNote goodsReceipt;

    /**
     * Phiếu mua vỏ rỗng nguồn (nếu hóa đơn công nợ được sinh tự động từ mua vỏ).
     * Dùng để tránh tính trùng chi phí giữa phiếu mua vỏ và hóa đơn NCC.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_mua_vo_id")
    private EmptyShellPurchase emptyShellPurchase;

    @Column(name = "tien_truoc_thue", nullable = false)
    @Builder.Default
    private Double subtotal = 0.0;

    @Column(name = "tien_thue", nullable = false)
    @Builder.Default
    private Double vatAmount = 0.0;

    @Column(name = "tong_tien", nullable = false)
    @Builder.Default
    private Double totalAmount = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private SupplierInvoiceStatus status = SupplierInvoiceStatus.DRAFT;

    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_ghi_id")
    private User recordedBy;

    @Column(name = "thoi_gian_ghi")
    private LocalDateTime recordedAt;

    @Column(name = "thoi_gian_thanh_toan")
    private LocalDateTime paidAt;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "supplierInvoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<SupplierInvoiceItem> items = new ArrayList<>();

    public void addItem(SupplierInvoiceItem item) {
        if (this.items == null) {
            this.items = new ArrayList<>();
        }
        item.setSupplierInvoice(this);
        this.items.add(item);
    }

    /**
     * Tính lại tổng tiền từ các dòng chi tiết.
     */
    public void recalculateTotals() {
        double subtotal = 0.0;
        double vat = 0.0;
        if (items != null) {
            for (SupplierInvoiceItem item : items) {
                item.recalculate();
                subtotal += item.getLineSubtotal() != null ? item.getLineSubtotal() : 0.0;
                vat += item.getLineVatAmount() != null ? item.getLineVatAmount() : 0.0;
            }
        }
        this.subtotal = round(subtotal);
        this.vatAmount = round(vat);
        this.totalAmount = round(this.subtotal + this.vatAmount);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = SupplierInvoiceStatus.DRAFT;
        }
        if (this.subtotal == null) {
            this.subtotal = 0.0;
        }
        if (this.vatAmount == null) {
            this.vatAmount = 0.0;
        }
        if (this.totalAmount == null) {
            this.totalAmount = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
