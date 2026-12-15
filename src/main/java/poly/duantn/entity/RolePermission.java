package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.PermissionCode;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6A - P6A-1: Quyền gán cho vai trò.
 * Bảng: vai_tro_quyen
 *
 * <p>Mỗi dòng là một cặp (vai trò, mã quyền). Unique theo cặp để seed idempotent.</p>
 */
@Entity
@Table(
        name = "vai_tro_quyen",
        uniqueConstraints = @UniqueConstraint(
                name = "UK_VaiTroQuyen_VaiTro_MaQuyen",
                columnNames = {"vai_tro_id", "ma_quyen"}
        ),
        indexes = @Index(name = "IX_VaiTroQuyen_VaiTro", columnList = "vai_tro_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "role")
@EqualsAndHashCode(exclude = "role")
public class RolePermission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vai_tro_id", nullable = false)
    private RoleDefinition role;

    @Enumerated(EnumType.STRING)
    @Column(name = "ma_quyen", nullable = false, length = 80)
    private PermissionCode permissionCode;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
