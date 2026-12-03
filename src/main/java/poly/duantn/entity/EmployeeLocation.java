package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity lưu vị trí GPS trực tiếp và trạng thái sẵn sàng của nhân viên giao hàng (Shipper)
 * Bảng: employee_locations
 */
@Entity
@Table(name = "employee_locations")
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
    @JoinColumn(name = "employee_id", nullable = false, unique = true)
    private User employee;

    @Column(name = "latitude", nullable = false)
    private Double latitude;

    @Column(name = "longitude", nullable = false)
    private Double longitude;

    @Column(name = "availability_status", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private String availabilityStatus = "OFFLINE";

    @Column(name = "active_orders_count", nullable = false)
    @Builder.Default
    private Integer activeOrdersCount = 0;

    @Column(name = "updated_at", nullable = false)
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
