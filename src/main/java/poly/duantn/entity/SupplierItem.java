package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Loại hàng do Nhà cung cấp cung cấp.
 * Mỗi NCC định nghĩa danh sách loại gas họ cung cấp (tên tự do), kèm giá hợp đồng.
 * Khi lập đơn đặt hàng: chọn NCC → chọn từ loại gas NCC này cung cấp.
 */
@Entity
@Table(name = "mat_hang_ncc", uniqueConstraints = {
    @UniqueConstraint(name = "UK_MatHangNCC_NCC_LoaiGas", columnNames = {"nha_cung_cap_id", "ten_loai_gas"})
})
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

    /** Tên loại gas do NCC cung cấp (ví dụ: "H-Gas 12kg", "Gas công nghiệp 45kg") */
    @Column(name = "ten_loai_gas", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String gasTypeName;

    @Column(name = "don_gia", nullable = false)
    private Double unitPrice;

    @Column(name = "uu_tien", nullable = false)
    private Boolean isPreferred;

    @Column(name = "hieu_luc", nullable = false)
    private Boolean isActive;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String notes;

    /** Thời điểm giá NCC được cập nhật gần nhất (từ báo giá / xác nhận đơn) */
    @Column(name = "cap_nhat_gia_gan_nhat")
    private LocalDateTime lastPriceUpdatedAt;

    @CreationTimestamp
    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;
}
