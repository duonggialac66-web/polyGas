package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.GoodsReceiptStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 2 - P2-1: Phiếu nhận hàng (Goods Receipt Note)
 * Bảng: phieu_nhan_hang
 */
@Entity
@Table(
    name = "phieu_nhan_hang",
    indexes = {
        @Index(name = "IX_PhieuNhanHang_MaPhieu", columnList = "ma_phieu"),
        @Index(name = "IX_PhieuNhanHang_PO", columnList = "don_nhap_hang_id"),
        @Index(name = "IX_PhieuNhanHang_NgayNhan", columnList = "ngay_nhan"),
        @Index(name = "IX_PhieuNhanHang_TrangThai", columnList = "trang_thai")
    },
    uniqueConstraints = {
        @UniqueConstraint(name = "UK_PhieuNhanHang_MaPhieu", columnNames = "ma_phieu")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"items", "delivery"})
@EqualsAndHashCode(exclude = {"items", "delivery"})
public class GoodsReceiptNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Mã phiếu nhận hàng: GRN-001, GRN-002, ...
     */
    @Column(name = "ma_phieu", nullable = false, unique = true, length = 50, columnDefinition = "NVARCHAR(50)")
    private String receiptCode;

    /**
     * Đơn đặt hàng NCC tham chiếu
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_nhap_hang_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    /**
     * Nhà cung cấp
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nha_cung_cap_id", nullable = false)
    private Supplier supplier;

    /** Đợt giao NCC tương ứng (nếu NCC đã chia đợt) */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dot_giao_id")
    private PurchaseOrderDelivery delivery;

    /**
     * Người nhận hàng
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_nhan_id", nullable = false)
    private User receivedBy;

    /**
     * Người xác nhận phiếu (thường là quản lý kho)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_xac_nhan_id")
    private User confirmedBy;

    /**
     * Nhân viên kiểm kê / kiểm tra chất lượng (lưu khi inspect)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_kiem_tra_id")
    private User inspectedBy;

    @Column(name = "thoi_gian_kiem_tra")
    private LocalDateTime inspectedAt;

    /**
     * Trạng thái: DRAFT, COUNTING, INSPECTED, CONFIRMED, CANCELLED
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private GoodsReceiptStatus status = GoodsReceiptStatus.DRAFT;

    /**
     * Ngày nhận hàng thực tế
     */
    @Column(name = "ngay_nhan", nullable = false)
    private LocalDate receivedAt;

    /**
     * Thời điểm xác nhận phiếu (khi status = CONFIRMED)
     */
    @Column(name = "thoi_gian_xac_nhan")
    private LocalDateTime confirmedAt;

    /**
     * Ghi chú
     */
    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String note;

    /**
     * Chi tiết phiếu nhận hàng
     */
    @OneToMany(mappedBy = "goodsReceiptNote", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<GoodsReceiptItem> items = new ArrayList<>();

    /**
     * Thời điểm tạo phiếu
     */
    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Thời điểm cập nhật cuối
     */
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Helper thêm dòng sản phẩm vào phiếu
     */
    public void addItem(GoodsReceiptItem item) {
        if (this.items == null) {
            this.items = new ArrayList<>();
        }
        item.setGoodsReceiptNote(this);
        this.items.add(item);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = GoodsReceiptStatus.DRAFT;
        }
        if (this.receivedAt == null) {
            this.receivedAt = LocalDate.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
