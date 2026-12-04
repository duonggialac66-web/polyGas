package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "customers", indexes = {
        @Index(name = "IX_Customers_NameHash", columnList = "name_hash", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Liên kết tài khoản đăng nhập (nullable nếu là khách do shipper tạo tại chỗ)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "name", nullable = false, columnDefinition = "NVARCHAR(255)")
    private String name;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "address", length = 500, columnDefinition = "NVARCHAR(500)")
    private String address;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    /**
     * Phân loại khách hàng: LE (Khách lẻ) / SI (Khách sỉ, quán ăn, đại lý)
     */
    @Column(name = "customer_tier", nullable = false, length = 20, columnDefinition = "NVARCHAR(20) DEFAULT 'LE'")
    @Builder.Default
    private String customerTier = "LE";

    /**
     * Tổng số vỏ rỗng khách hàng đang nợ kho
     */
    @Column(name = "owed_empty_qty", nullable = false, columnDefinition = "INT DEFAULT 0")
    @Builder.Default
    private Integer owedEmptyQty = 0;

    /**
     * Chu kỳ hết gas trung bình (ngày) phục vụ dự đoán AI
     */
    @Column(name = "avg_refill_days")
    private Integer avgRefillDays;

    @Column(name = "last_order_date")
    private LocalDate lastOrderDate;

    @Column(name = "notes", columnDefinition = "NVARCHAR(MAX)")
    private String notes;

    @Column(name = "name_hash", length = 255, unique = true)
    private String nameHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.customerTier == null || this.customerTier.isBlank()) {
            this.customerTier = "LE";
        }
        if (this.owedEmptyQty == null) {
            this.owedEmptyQty = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
