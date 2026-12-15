package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.ApprovalType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6B - P6B-4: Chính sách ngưỡng phê duyệt theo từng loại nghiệp vụ.
 * Bảng: chinh_sach_phe_duyet
 */
@Entity
@Table(
        name = "chinh_sach_phe_duyet",
        uniqueConstraints = @UniqueConstraint(
                name = "UK_ChinhSachPheDuyet_Loai",
                columnNames = {"loai_phe_duyet"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_phe_duyet", nullable = false, length = 50)
    private ApprovalType approvalType;

    @Column(name = "ten_chinh_sach", nullable = false, length = 150, columnDefinition = "NVARCHAR(150)")
    private String policyName;

    @Column(name = "nguong_gia_tri", nullable = false)
    private Double thresholdAmount;

    @Column(name = "bat_buoc_phe_duyet", nullable = false)
    private boolean requireApproval;

    @Column(name = "mo_ta", length = 500, columnDefinition = "NVARCHAR(500)")
    private String description;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
