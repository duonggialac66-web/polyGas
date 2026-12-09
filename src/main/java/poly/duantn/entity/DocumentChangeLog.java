package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity bảng nhat_ky_thay_doi: Nhật ký sửa/hủy/thao tác phiếu bắt buộc lý do
 */
@Entity
@Table(
    name = "nhat_ky_thay_doi",
    indexes = {
        @Index(name = "IX_NhatKyTD_Loai_TaiLieu", columnList = "loai_tai_lieu, tai_lieu_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentChangeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thuc_hien_id", nullable = false)
    private User performedBy;

    @Column(name = "loai_tai_lieu", nullable = false, length = 50, columnDefinition = "NVARCHAR(50)")
    private String documentType;

    @Column(name = "tai_lieu_id", nullable = false)
    private UUID documentId;

    @Column(name = "ma_tai_lieu", length = 100, columnDefinition = "NVARCHAR(100)")
    private String documentCode;

    @Column(name = "loai_hanh_dong", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private String actionType;

    @Column(name = "ly_do", nullable = false, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reason;

    @Column(name = "du_lieu_cu", columnDefinition = "NVARCHAR(MAX)")
    private String oldDataJson;

    @Column(name = "du_lieu_moi", columnDefinition = "NVARCHAR(MAX)")
    private String newDataJson;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
