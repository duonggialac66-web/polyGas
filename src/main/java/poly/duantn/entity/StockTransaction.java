package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;

/**
 * Entity bảng nhat_ky_kho: Nhật ký biến động tồn kho.
 * Mỗi lần thay đổi inventories.full_quantity / empty_quantity đều sinh một dòng
 * để luôn đối chiếu được tồn đầu kỳ - nhập - xuất - tồn cuối kỳ.
 *
 * Lưu ý: cột batch_id của bảng gốc không được ánh xạ (không quản lý theo lô).
 */
@Entity
@Table(name = "nhat_ky_kho")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"inventory", "performedBy", "supplier"})
@EqualsAndHashCode(exclude = {"inventory", "performedBy", "supplier"})
public class StockTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nha_cung_cap_id")
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thuc_hien_id", nullable = false)
    private User performedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_giao_dich", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private StockTransactionType transactionType;

    /**
     * Chiều tồn kho bị tác động. NULL với dữ liệu cũ phát sinh trước khi có nhật ký chi tiết.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "chieu_ton", length = 10, columnDefinition = "NVARCHAR(10)")
    private StockQuantityType quantityType;

    @Column(name = "bien_dong", nullable = false)
    private Integer quantityChange;

    @Column(name = "truoc_khi", nullable = false)
    private Integer quantityBefore;

    @Column(name = "sau_khi", nullable = false)
    private Integer quantityAfter;

    /**
     * Mã chứng từ tham chiếu: mã đơn nhập, mã đơn khách, mã phiếu kiểm kê...
     */
    @Column(name = "ma_tham_chieu", length = 100, columnDefinition = "NVARCHAR(100)")
    private String referenceId;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String notes;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.quantityChange == null) {
            this.quantityChange = 0;
        }
        if (this.quantityBefore == null) {
            this.quantityBefore = 0;
        }
        if (this.quantityAfter == null) {
            this.quantityAfter = 0;
        }
    }
}
