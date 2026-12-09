package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity lưu vị trí GPS trực tiếp và trạng thái sẵn sàng của nhân viên giao hàng (Shipper)
 * Bảng: vi_tri_nhan_vien
 */
@Entity
@Table(name = "vi_tri_nhan_vien")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_vien_id", nullable = false, unique = true)
    private User employee;

    @Column(name = "vi_do", nullable = false)
    private Double latitude;

    @Column(name = "kinh_do", nullable = false)
    private Double longitude;

    @Column(name = "trang_thai_san_sang", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private String availabilityStatus = "OFFLINE";

    @Column(name = "so_don_dang_giao", nullable = false)
    @Builder.Default
    private Integer activeOrdersCount = 0;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.updatedAt = LocalDateTime.now();
        if (this.availabilityStatus == null || this.availabilityStatus.isBlank()) {
            this.availabilityStatus = "OFFLINE";
        }
        if (this.activeOrdersCount == null) {
            this.activeOrdersCount = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        if (this.availabilityStatus == null || this.availabilityStatus.isBlank()) {
            this.availabilityStatus = "OFFLINE";
        }
        if (this.activeOrdersCount == null) {
            this.activeOrdersCount = 0;
        }
    }
}
