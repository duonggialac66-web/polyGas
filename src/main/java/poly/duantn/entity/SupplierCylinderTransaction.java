package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.SupplierCylinderTransactionType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity bảng giao_dich_vo_ncc: sổ công nợ vỏ bình với Nhà cung cấp.
 * Mỗi lần phát sinh nợ vỏ (nhập hàng), trả vỏ hoặc điều chỉnh đều ghi 1 dòng kèm số dư sau giao dịch.
 */
@Entity
@Table(name = "giao_dich_vo_ncc")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"supplier", "inventory", "purchaseOrder", "performedBy"})
@EqualsAndHashCode(exclude = {"supplier", "inventory", "purchaseOrder", "performedBy"})
public class SupplierCylinderTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nha_cung_cap_id", nullable = false)
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_giao_dich", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private SupplierCylinderTransactionType transactionType;

    /**
     * Thay đổi số vỏ nợ: dương = tăng nợ, âm = giảm nợ (trả vỏ)
     */
    @Column(name = "bien_dong", nullable = false)
    private Integer quantityChange;

    /**
     * Số vỏ còn nợ NCC ngay sau giao dịch này
     */
    @Column(name = "so_du_sau", nullable = false)
    private Integer balanceAfter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_nhap_id")
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thuc_hien_id")
    private User performedBy;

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
        if (this.balanceAfter == null) {
            this.balanceAfter = 0;
        }
    }
}
