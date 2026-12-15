package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.ApprovalType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6B - P6B-4: Yêu cầu phê duyệt nghiệp vụ vượt ngưỡng.
 * Bảng: yeu_cau_phe_duyet
 */
@Entity
@Table(
        name = "yeu_cau_phe_duyet",
        indexes = {
                @Index(name = "IX_YeuCauPheDuyet_TrangThai", columnList = "trang_thai"),
                @Index(name = "IX_YeuCauPheDuyet_Loai", columnList = "loai_phe_duyet"),
                @Index(name = "IX_YeuCauPheDuyet_DoiTuong", columnList = "loai_doi_tuong,doi_tuong_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"requester", "approver"})
@EqualsAndHashCode(exclude = {"requester", "approver"})
public class ApprovalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_phe_duyet", nullable = false, length = 50)
    private ApprovalType approvalType;

    @Column(name = "loai_doi_tuong", length = 100, columnDefinition = "NVARCHAR(100)")
    private String entityType;

    @Column(name = "doi_tuong_id")
    private UUID entityId;

    @Column(name = "gia_tri")
    private Double amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 30)
    @Builder.Default
    private ApprovalStatus status = ApprovalStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_yeu_cau_id", nullable = false)
    private User requester;

    @Column(name = "ly_do_yeu_cau", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String requestReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_duyet_id")
    private User approver;

    @Column(name = "phan_hoi_duyet", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String approvalComment;

    @Column(name = "thoi_diem_yeu_cau", nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    @Column(name = "thoi_diem_xu_ly")
    private LocalDateTime resolvedAt;

    @PrePersist
    protected void onCreate() {
        if (this.requestedAt == null) {
            this.requestedAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = ApprovalStatus.PENDING;
        }
    }
}
