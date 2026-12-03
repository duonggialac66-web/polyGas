package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity bảng suppliers: Nhà cung cấp & Theo dõi số lượng vỏ bình đang nợ NCC
 */
@Entity
@Table(name = "suppliers")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 255, columnDefinition = "NVARCHAR(255)")
    private String name;

    @Column(name = "phone", length = 20, columnDefinition = "NVARCHAR(20)")
    private String phone;

    @Column(name = "address", length = 500, columnDefinition = "NVARCHAR(500)")
    private String address;

    @Column(name = "tax_code", length = 50, columnDefinition = "NVARCHAR(50)")
    private String taxCode;

    @Column(name = "contact_person", length = 255, columnDefinition = "NVARCHAR(255)")
    private String contactPerson;

    @Column(name = "owed_empty_qty", nullable = false)
    @Builder.Default
    private Integer owedEmptyQty = 0;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.owedEmptyQty == null) {
            this.owedEmptyQty = 0;
        }
        if (this.isActive == null) {
            this.isActive = true;
        }
    }
}
