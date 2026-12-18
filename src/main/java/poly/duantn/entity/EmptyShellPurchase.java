package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phiếu mua vỏ bình rỗng (mua từ NCC hoặc mua lẻ).
 * Bảng: phieu_mua_vo
 *
 * <p>Khi tạo phiếu: cộng tồn vỏ rỗng qua InventoryService (ledger emptyShell=true,
 * referenceType=EMPTY_SHELL_PURCHASE). Nếu còn nợ NCC thì tự sinh hóa đơn NCC
 * trạng thái RECORDED gắn với phiếu này để theo dõi công nợ phải trả.</p>
 */
@Entity
@Table(
        name = "phieu_mua_vo",
        indexes = {
                @Index(name = "IX_PhieuMuaVo_NhaCungCap", columnList = "nha_cung_cap_id"),
                @Index(name = "IX_PhieuMuaVo_TonKho", columnList = "ton_kho_id"),
                @Index(name = "IX_PhieuMuaVo_NgayMua", columnList = "ngay_mua"),
                @Index(name = "IX_PhieuMuaVo_PhieuNhan", columnList = "phieu_nhan_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_PhieuMuaVo_MaPhieu", columnNames = "ma_phieu")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"supplier", "inventory", "createdBy", "goodsReceipt"})
@EqualsAndHashCode(exclude = {"supplier", "inventory", "createdBy", "goodsReceipt"})
public class EmptyShellPurchase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ma_phieu", nullable = false, unique = true, length = 50, columnDefinition = "NVARCHAR(50)")
    private String code;

    /**
     * Nhà cung cấp bán vỏ rỗng. Null nếu mua lẻ/không ghi công nợ.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nha_cung_cap_id")
    private Supplier supplier;

    /**
     * Phiếu nhận hàng nguồn (nếu mua vỏ phát sinh khi NCC giao hàng).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_nhan_id")
    private GoodsReceiptNote goodsReceipt;

    /**
     * Loại tồn kho được cộng vỏ rỗng.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    @Column(name = "so_luong", nullable = false)
    private Integer quantity;

    @Column(name = "don_gia", nullable = false)
    @Builder.Default
    private Double unitPrice = 0.0;

    @Column(name = "thanh_tien", nullable = false)
    @Builder.Default
    private Double totalAmount = 0.0;

    @Column(name = "ngay_mua", nullable = false)
    private LocalDate purchaseDate;

    /**
     * Số tiền đã trả ngay cho NCC khi mua.
     */
    @Column(name = "da_thanh_toan", nullable = false)
    @Builder.Default
    private Double paidAmount = 0.0;

    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_tao_id")
    private User createdBy;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Số tiền còn nợ NCC = thành tiền - đã trả (không âm).
     */
    public double remainingDebt() {
        double total = totalAmount != null ? totalAmount : 0.0;
        double paid = paidAmount != null ? paidAmount : 0.0;
        return Math.max(0.0, Math.round((total - paid) * 100.0) / 100.0);
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
        if (this.purchaseDate == null) {
            this.purchaseDate = LocalDate.now();
        }
        if (this.unitPrice == null) {
            this.unitPrice = 0.0;
        }
        if (this.paidAmount == null) {
            this.paidAmount = 0.0;
        }
        if (this.totalAmount == null) {
            int qty = this.quantity != null ? this.quantity : 0;
            this.totalAmount = Math.round(qty * this.unitPrice * 100.0) / 100.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
