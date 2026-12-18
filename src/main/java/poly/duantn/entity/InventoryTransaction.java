package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 1 - P1-1: Nhật ký kho
 * Bảng: nhat_ky_kho
 * Ghi lại mọi biến động tồn kho (tăng/giảm) với idempotency
 */
@Entity
@Table(
    name = "nhat_ky_kho",
    indexes = {
        @Index(name = "IX_NhatKyKho_ContainerType", columnList = "loai_binh"),
        @Index(name = "IX_NhatKyKho_CreatedAt", columnList = "ngay_tao"),
        @Index(name = "IX_NhatKyKho_ReferenceId", columnList = "ma_tham_chieu")
    },
    uniqueConstraints = {
        @UniqueConstraint(name = "UK_NhatKyKho_IdempotencyKey", columnNames = "idempotency_key")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Tham chiếu Inventory (optional, có thể null nếu xóa inventory)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    /**
     * Snapshot loại bình tại thời điểm giao dịch (để tra cứu khi inventory bị xóa)
     */
    @Column(name = "loai_binh", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String containerType;

    /**
     * Loại tồn kho được ghi nhận: false = bình đầy (fullQuantity),
     * true = vỏ rỗng (emptyQuantity). Dữ liệu cũ null được hiểu là bình đầy.
     */
    @Column(name = "la_vo_rong")
    @Builder.Default
    private Boolean emptyShell = false;

    /**
     * Loại giao dịch: IMPORT, EXPORT, ADJUST, RETURN_IN, RETURN_OUT, TRANSFER, STOCKTAKE
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "loai_giao_dich", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private InventoryTransactionType type;

    /**
     * Hướng: IN (tăng) hoặc OUT (giảm)
     */
    @Column(name = "huong", nullable = false, length = 10, columnDefinition = "NVARCHAR(10)")
    private String direction; // "IN" hoặc "OUT"

    /**
     * Số lượng thay đổi (luôn dương)
     */
    @Column(name = "so_luong", nullable = false)
    private Integer quantity;

    /**
     * Tồn trước khi thay đổi
     */
    @Column(name = "ton_truoc", nullable = false)
    private Integer beforeQuantity;

    /**
     * Tồn sau khi thay đổi
     */
    @Column(name = "ton_sau", nullable = false)
    private Integer afterQuantity;

    /**
     * Loại chứng từ: PURCHASE_ORDER, GOODS_RECEIPT, CUSTOMER_ORDER, DELIVERY_REPORT, STOCKTAKE, MANUAL
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "loai_tham_chieu", nullable = false, length = 30, columnDefinition = "NVARCHAR(30)")
    private InventoryReferenceType referenceType;

    /**
     * Mã chứng từ: "PO-001", "GRN-001", "SO-123", "DR-456"
     */
    @Column(name = "ma_tham_chieu", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String referenceId;

    /**
     * Idempotency key để tránh ghi log trùng lặp
     * Format: "{referenceType}:{referenceId}:{inventoryId}:{direction}"
     * VD: "DELIVERY_REPORT:abc-123:inv-uuid:OUT"
     */
    @Column(name = "idempotency_key", nullable = false, unique = true, length = 200)
    private String idempotencyKey;

    /**
     * Ghi chú bổ sung
     */
    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    /**
     * User thực hiện giao dịch
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thuc_hien_id")
    private User performedBy;

    /**
     * Thời điểm tạo (không sửa)
     */
    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.emptyShell == null) {
            this.emptyShell = false;
        }
        
        // Validate công thức tồn
        int expected = beforeQuantity + ("IN".equalsIgnoreCase(direction) ? quantity : -quantity);
        if (expected != afterQuantity) {
            throw new IllegalStateException(
                String.format("Công thức tồn không khớp: %d %s %d != %d", 
                    beforeQuantity, direction, quantity, afterQuantity)
            );
        }
    }
}
