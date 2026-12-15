package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6B - P6B-2: Nhật ký kiểm toán bất biến.
 * Bảng: nhat_ky_kiem_toan
 *
 * <p>Không có API sửa/xóa. {@code actorUserId} lưu dạng UUID thô (không khóa
 * ngoại) để log vẫn còn khi tài khoản bị xóa.</p>
 */
@Entity
@Table(
        name = "nhat_ky_kiem_toan",
        indexes = {
                @Index(name = "IX_NhatKyKiemToan_HanhDong", columnList = "ma_hanh_dong"),
                @Index(name = "IX_NhatKyKiemToan_DoiTuong", columnList = "loai_doi_tuong,doi_tuong_id"),
                @Index(name = "IX_NhatKyKiemToan_ThoiDiem", columnList = "thoi_diem")
        }
)
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "nguoi_thuc_hien_id")
    private UUID actorUserId;

    @Column(name = "ma_hanh_dong", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String actionCode;

    @Column(name = "loai_doi_tuong", length = 100, columnDefinition = "NVARCHAR(100)")
    private String entityType;

    @Column(name = "doi_tuong_id")
    private UUID entityId;

    @Column(name = "du_lieu_truoc", columnDefinition = "NVARCHAR(MAX)")
    private String beforeJson;

    @Column(name = "du_lieu_sau", columnDefinition = "NVARCHAR(MAX)")
    private String afterJson;

    @Column(name = "ly_do", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reason;

    @Column(name = "thoi_diem", nullable = false, updatable = false)
    private LocalDateTime occurredAt;

    @Column(name = "nguon", length = 50, columnDefinition = "NVARCHAR(50)")
    private String source;

    @Column(name = "ma_tuong_quan", length = 100, columnDefinition = "NVARCHAR(100)")
    private String correlationId;

    @PrePersist
    protected void onCreate() {
        if (this.occurredAt == null) {
            this.occurredAt = LocalDateTime.now();
        }
    }
}
