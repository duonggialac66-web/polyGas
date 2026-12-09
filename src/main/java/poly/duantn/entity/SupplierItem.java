package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Ánh xạ Nhà cung cấp cung cấp loại bình gas nào, kèm giá hợp đồng và trạng thái.
 * Một NCC có thể cung cấp nhiều loại bình, một loại bình có thể có nhiều NCC.
 */
@Entity
@Table(name = "mat_hang_ncc")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nha_cung_cap_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    @Column(name = "don_gia", nullable = false)
    private Double unitPrice;

    @Column(name = "so_ngay_giao")
    private Integer leadTimeDays;

    @Column(name = "uu_tien", nullable = false)
    private Boolean isPreferred;

    @Column(name = "hieu_luc", nullable = false)
    private Boolean isActive;

    @Column(name = "ghi_chu", length = 500)
    private String notes;

    @CreationTimestamp
    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;
}
