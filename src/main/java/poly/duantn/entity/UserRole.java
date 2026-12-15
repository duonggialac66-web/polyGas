package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6A - P6A-1: Gán vai trò cho người dùng theo thời hạn.
 * Bảng: nguoi_dung_vai_tro
 *
 * <p>Một người dùng có thể có nhiều vai trò. Vai trò chỉ có hiệu lực khi
 * {@code validFrom <= now}, {@code validTo null hoặc >= now} và chưa bị thu hồi
 * ({@code revokedAt null}).</p>
 */
@Entity
@Table(
        name = "nguoi_dung_vai_tro",
        indexes = {
                @Index(name = "IX_NguoiDungVaiTro_NguoiDung", columnList = "nguoi_dung_id"),
                @Index(name = "IX_NguoiDungVaiTro_VaiTro", columnList = "vai_tro_id"),
                @Index(name = "IX_NguoiDungVaiTro_Cap", columnList = "nguoi_dung_id,vai_tro_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"user", "role", "assignedBy", "revokedBy"})
@EqualsAndHashCode(exclude = {"user", "role", "assignedBy", "revokedBy"})
public class UserRole {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vai_tro_id", nullable = false)
    private RoleDefinition role;

    @Column(name = "hieu_luc_tu", nullable = false)
    private LocalDateTime validFrom;

    @Column(name = "hieu_luc_den")
    private LocalDateTime validTo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_cap_id")
    private User assignedBy;

    @Column(name = "thoi_gian_cap", nullable = false)
    private LocalDateTime assignedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thu_hoi_id")
    private User revokedBy;

    @Column(name = "thoi_gian_thu_hoi")
    private LocalDateTime revokedAt;

    /** Phase 6B - P6B-5: lý do cấp/thu hồi vai trò (audit nghiệp vụ). */
    @Column(name = "ly_do", length = 500, columnDefinition = "NVARCHAR(500)")
    private String reason;

    @PrePersist
    protected void onCreate() {
        if (this.validFrom == null) {
            this.validFrom = LocalDateTime.now();
        }
        if (this.assignedAt == null) {
            this.assignedAt = LocalDateTime.now();
        }
    }
}
