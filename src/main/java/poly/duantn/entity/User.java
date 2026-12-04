package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.ManagerPermission;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, columnDefinition = "NVARCHAR(255)")
    private String name;

    @Column(name = "username", nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    @Builder.Default
    private Role role = Role.EMPLOYEE;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "base_salary", nullable = false)
    @Builder.Default
    private Double baseSalary = 0.0;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    /**
     * Danh sách quyền giới hạn được Admin cấp khi bổ nhiệm nhân viên làm Quản lý (MANAGER)
     * Lưu dạng chuỗi phân tách dấu phẩy, VD: VIEW_DASHBOARD,MANAGE_INVENTORY
     */
    @Column(name = "permissions", length = 500, columnDefinition = "NVARCHAR(500)")
    private String permissions;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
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
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @Transient
    public List<String> getPermissionList() {
        if (this.role != Role.MANAGER) {
            return List.of();
        }
        return ManagerPermission.parseStorageString(this.permissions);
    }
}

