package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.CylinderTransactionType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 4 - P4-1: Sổ giao dịch vỏ bình của khách hàng.
 *
 * <p>Mỗi lần giao bình đầy (phát sinh nghĩa vụ trả vỏ) hoặc thu vỏ về đều ghi
 * một dòng. Không xóa dòng đã ghi; sửa sai bằng bút toán {@code ADJUST}.</p>
 */
@Entity
@Table(
        name = "giao_dich_vo",
        indexes = {
                @Index(name = "IX_GiaoDichVo_KhachHang", columnList = "khach_hang_id"),
                @Index(name = "IX_GiaoDichVo_DonHang", columnList = "don_hang_id"),
                @Index(name = "IX_GiaoDichVo_LoaiBinh", columnList = "loai_binh"),
                @Index(name = "IX_GiaoDichVo_ThoiGian", columnList = "thoi_gian")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_GiaoDichVo_IdempotencyKey", columnNames = "idempotency_key")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CylinderTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private Customer customer;

    /**
     * Đơn hàng phát sinh giao dịch (nullable với giao dịch nhập tay / đối chiếu).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_hang_id")
    private CustomerOrderEntity customerOrder;

    /**
     * Loại tồn kho tương ứng. Null với vỏ lạ.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    /**
     * Snapshot loại bình tại thời điểm ghi (kể cả khi inventory bị xóa).
     */
    @Column(name = "loai_binh", length = 100, columnDefinition = "NVARCHAR(100)")
    private String cylinderType;

    @Enumerated(EnumType.STRING)
    @Column(name = "tinh_trang", length = 20, columnDefinition = "NVARCHAR(20)")
    private CylinderCondition condition;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_giao_dich", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private CylinderTransactionType type;

    /**
     * Số lượng. Luôn dương với GIVE_OUT/RETURN_IN; với ADJUST là chênh lệch có dấu.
     */
    @Column(name = "so_luong", nullable = false)
    private Integer quantity;

    /**
     * Tiền bù vỏ lạ / giá trị quy đổi (nếu có).
     */
    @Column(name = "so_tien")
    @Builder.Default
    private Double amount = 0.0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_ghi_id")
    private User recordedBy;

    @Column(name = "thoi_gian", nullable = false)
    private LocalDateTime transactionTime;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 200)
    private String idempotencyKey;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    @PrePersist
    protected void onCreate() {
        if (this.transactionTime == null) {
            this.transactionTime = LocalDateTime.now();
        }
        if (this.amount == null) {
            this.amount = 0.0;
        }
        if (this.type != CylinderTransactionType.ADJUST && (this.quantity == null || this.quantity <= 0)) {
            throw new IllegalStateException("Số lượng giao dịch vỏ phải > 0");
        }
    }
}
