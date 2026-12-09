package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity lưu thông báo Real-time cho người dùng trong hệ thống PolyGas Enterprise
 * Bảng: thong_bao
 */
@Entity
@Table(name = "thong_bao")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_nhan_id", nullable = false)
    private User recipient;

    @Column(name = "tieu_de", nullable = false, length = 255, columnDefinition = "NVARCHAR(255)")
    private String title;

    @Column(name = "noi_dung", nullable = false, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String message;

    @Column(name = "loai", nullable = false, length = 50, columnDefinition = "NVARCHAR(50)")
    private String type;

    @Column(name = "ma_tham_chieu", length = 100, columnDefinition = "NVARCHAR(100)")
    private String referenceId;

    @Column(name = "da_doc", nullable = false)
    @Builder.Default
    private Boolean isRead = false;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.isRead == null) {
            this.isRead = false;
        }
    }
}
