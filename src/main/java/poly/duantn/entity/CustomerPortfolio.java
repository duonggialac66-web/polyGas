package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6B - P6B-1: Danh mục khách hàng do một nhân viên sales phụ trách.
 * Bảng: customer_portfolio
 *
 * <p>Một khách có thể được gán cho nhiều sales theo thời gian; chỉ dòng còn hiệu
 * lực ({@code validFrom <= now}, {@code validTo null hoặc >= now}, chưa thu hồi)
 * mới được dùng để kiểm tra data scope {@code CUSTOMER_PORTFOLIO}.</p>
 */
@Entity
@Table(
        name = "customer_portfolio",
        indexes = {
                @Index(name = "IX_CustomerPortfolio_KhachHang", columnList = "khach_hang_id"),
                @Index(name = "IX_CustomerPortfolio_Sales", columnList = "nhan_vien_sales_id"),
                @Index(name = "IX_CustomerPortfolio_HieuLuc", columnList = "khach_hang_id,nhan_vien_sales_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"customer", "salesUser", "assignedBy"})
@EqualsAndHashCode(exclude = {"customer", "salesUser", "assignedBy"})
public class CustomerPortfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nhan_vien_sales_id", nullable = false)
    private User salesUser;

    @Column(name = "hieu_luc_tu", nullable = false)
    private LocalDateTime validFrom;

    @Column(name = "hieu_luc_den")
    private LocalDateTime validTo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_giao_id")
    private User assignedBy;

    @Column(name = "thoi_gian_giao", nullable = false)
    private LocalDateTime assignedAt;

    @Column(name = "thoi_gian_thu_hoi")
    private LocalDateTime revokedAt;

    @Column(name = "ly_do", length = 500, columnDefinition = "NVARCHAR(500)")
    private String reason;

    @PrePersist
    protected void onCreate() {
        if (this.validFrom == null) {
            this.validFrom = LocalDateTime.now();
        }
        if (this.assignedAt == null) {
            this.assignedAt = LocalDateTime.now();
        }
    }
}
