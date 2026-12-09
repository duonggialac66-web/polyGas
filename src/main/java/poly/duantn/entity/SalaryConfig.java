package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "cau_hinh_hoa_hong")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Khóa ngoại chuẩn liên kết trực tiếp tới loại bình gas trong kho
     * Ràng buộc duy nhất unique = true để đảm bảo mỗi loại bình chỉ có đúng 1 cấu
     * hình hoa hồng
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false, unique = true)
    private Inventory inventory;

    @Column(name = "hoa_hong_moi_don", nullable = false)
    @Builder.Default
    private Double commissionPerUnit = 0.0;

    @Column(name = "nguong_moc_thuong")
    private Integer milestoneBonusThreshold;

    @Column(name = "tien_thuong_moc")
    private Double milestoneBonusAmount;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.updatedAt = LocalDateTime.now();
        if (this.commissionPerUnit == null) {
            this.commissionPerUnit = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
