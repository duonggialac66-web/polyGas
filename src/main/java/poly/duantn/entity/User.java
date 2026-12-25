package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "nguoi_dung")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ten", nullable = false, columnDefinition = "NVARCHAR(255)")
    private String name;

    public String getFullName() {
        return name;
    }

    @Column(name = "ten_dang_nhap", nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "mat_khau", nullable = false)
    private String password;

    @Column(name = "thay_mat_khau_luc")
    private LocalDateTime passwordChangedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "vai_tro", nullable = false, length = 50)
    @Builder.Default
    private Role role = Role.EMPLOYEE;

    @Column(name = "so_dien_thoai", length = 20)
    private String phone;

    @Column(name = "ngay_vao_lam")
    private LocalDate startDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "ly_do_khoa", columnDefinition = "NVARCHAR(500)")
    private String lockReason;

    @Column(name = "so_lan_sai_mk")
    @Builder.Default
    private Integer failedLoginAttempts = 0;

    @Column(name = "khoa_den_luc")
    private LocalDateTime lockedUntil;

    @Column(name = "luong_co_ban", nullable = false)
    @Builder.Default
    private Double baseSalary = 0.0;

    @Column(name = "anh_dai_dien", length = 500)
    private String avatarUrl;

    /**
     * Phase 6A - P6A-3: Phiên bản token. Tăng lên khi cần thu hồi mọi phiên
     * đăng nhập cũ (đổi vai trò, khóa tài khoản, đổi mật khẩu...).
     */
    @Column(name = "phien_ban_token", nullable = false)
    @Builder.Default
    private Integer tokenVersion = 0;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.role == null) {
            this.role = Role.EMPLOYEE;
        }
        if (this.status == null) {
            this.status = UserStatus.ACTIVE;
        }
        if (this.baseSalary == null) {
            this.baseSalary = 0.0;
        }
        if (this.tokenVersion == null) {
            this.tokenVersion = 0;
        }
        if (this.failedLoginAttempts == null) {
            this.failedLoginAttempts = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
