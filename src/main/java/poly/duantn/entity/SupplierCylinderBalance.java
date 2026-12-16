package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Số dư công nợ vỏ bình với NCC theo từng loại bình.
 * Tổng các dòng của một NCC phải khớp Supplier.owedEmptyQty.
 */
@Entity
@Table(name = "so_du_vo_ncc", uniqueConstraints = {
        @UniqueConstraint(name = "UK_SoDuVoNCC_NCC_LoaiBinh", columnNames = {"nha_cung_cap_id", "loai_binh"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"supplier", "inventory"})
@EqualsAndHashCode(exclude = {"supplier", "inventory"})
public class SupplierCylinderBalance {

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

    @Column(name = "loai_binh", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String containerType;

    @Column(name = "so_vo_no", nullable = false)
    @Builder.Default
    private Integer owedQty = 0;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        if (this.owedQty == null) {
            this.owedQty = 0;
        }
        this.updatedAt = LocalDateTime.now();
    }
}
