package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6A - P6A-1: Vai trò hệ thống.
 * Bảng: vai_tro_he_thong
 *
 * <p>Không đặt tên entity là {@code Role} để tránh nhầm với enum legacy
 * {@link poly.duantn.entity.enums.Role}. Quan hệ người dùng - vai trò nằm ở
 * {@link UserRole}; quyền của vai trò nằm ở {@link RolePermission}.</p>
 */
@Entity
@Table(
        name = "vai_tro_he_thong",
        uniqueConstraints = @UniqueConstraint(name = "UK_VaiTroHeThong_Ma", columnNames = "ma")
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ma", nullable = false, length = 50, columnDefinition = "NVARCHAR(50)")
    private String code;

    @Column(name = "ten", nullable = false, length = 150, columnDefinition = "NVARCHAR(150)")
    private String name;

    @Column(name = "mo_ta", length = 500, columnDefinition = "NVARCHAR(500)")
    private String description;

    /** Vai trò mặc định do hệ thống sinh ra, không cho xóa. */
    @Column(name = "vai_tro_he_thong", nullable = false)
    @Builder.Default
    private boolean systemRole = true;

    /** Vai trò được bảo vệ (OWNER) — không được xóa/hạ cấp. */
    @Column(name = "vai_tro_bao_ve", nullable = false)
    @Builder.Default
    private boolean protectedRole = false;

    @Column(name = "hoat_dong", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
