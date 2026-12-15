package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 4 - P4-1: Số dư công nợ vỏ theo từng (khách hàng, loại bình).
 *
 * <p>Số dư luôn được tính lại từ {@link CylinderTransaction}; bảng này chỉ giữ
 * con số tổng hợp để truy vấn nhanh.</p>
 */
@Entity
@Table(
        name = "cong_no_vo",
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_CongNoVo_Khach_Loai",
                        columnNames = {"khach_hang_id", "loai_binh"})
        },
        indexes = {
                @Index(name = "IX_CongNoVo_KhachHang", columnList = "khach_hang_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CylinderDebt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private Customer customer;

    @Column(name = "loai_binh", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String cylinderType;

    @Column(name = "so_vo_no", nullable = false)
    @Builder.Default
    private Integer debtQuantity = 0;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime lastUpdated;

    @PrePersist
    protected void onCreate() {
        if (this.lastUpdated == null) {
            this.lastUpdated = LocalDateTime.now();
        }
        if (this.debtQuantity == null) {
            this.debtQuantity = 0;
        }
    }
}
