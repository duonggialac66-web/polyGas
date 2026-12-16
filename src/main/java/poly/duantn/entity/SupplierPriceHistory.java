package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.SupplierPriceSource;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Lịch sử giá NCC: lưu mọi lần thay đổi giá theo loại bình / loại gas
 * khi NCC báo giá hoặc xác nhận đơn. Không ghi đè giá lịch sử cũ.
 */
@Entity
@Table(name = "lich_su_gia_ncc", indexes = {
        @Index(name = "IX_LichSuGiaNCC_NCC", columnList = "nha_cung_cap_id"),
        @Index(name = "IX_LichSuGiaNCC_TonKho", columnList = "ton_kho_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"supplier", "inventory", "purchaseOrder", "performedBy"})
@EqualsAndHashCode(exclude = {"supplier", "inventory", "purchaseOrder", "performedBy"})
public class SupplierPriceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nha_cung_cap_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    @Column(name = "ten_loai_gas", length = 100, columnDefinition = "NVARCHAR(100)")
    private String gasTypeName;

    @Column(name = "gia_cu")
    private Double oldUnitPrice;

    @Column(name = "gia_moi", nullable = false)
    private Double newUnitPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "nguon_gia", nullable = false, length = 30, columnDefinition = "NVARCHAR(30)")
    private SupplierPriceSource source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_nhap_id")
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_ghi_nhan_id")
    private User performedBy;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
