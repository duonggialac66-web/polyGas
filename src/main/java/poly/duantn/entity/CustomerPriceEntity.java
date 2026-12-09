package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity bảng gia_rieng_khach: Bảng giá bán riêng cho từng khách hàng theo loại bình gas
 */
@Entity
@Table(
    name = "gia_rieng_khach",
    uniqueConstraints = {
        @UniqueConstraint(name = "UK_GiaRiengKhach_Khach_TonKho", columnNames = {"khach_hang_id", "ton_kho_id"})
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerPriceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    @Column(name = "gia_hien_tai", nullable = false)
    @Builder.Default
    private Double currentPrice = 0.0;

    @Column(name = "gia_truoc")
    private Double previousPrice;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.updatedAt = LocalDateTime.now();
        if (this.currentPrice == null) {
            this.currentPrice = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
