package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.DataScope;
import poly.duantn.entity.enums.PermissionCode;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 6B - P6B-1: Phạm vi dữ liệu của một quyền trong một vai trò.
 * Bảng: vai_tro_quyen_pham_vi
 *
 * <p>Scope gắn theo <b>từng quyền</b>, không gắn theo role. Một vai trò có thể có
 * nhiều quyền với các scope khác nhau (ví dụ SALES xem khách theo portfolio nhưng
 * xem tồn kho toàn cửa hàng).</p>
 */
@Entity
@Table(
        name = "vai_tro_quyen_pham_vi",
        uniqueConstraints = @UniqueConstraint(
                name = "UK_VaiTroQuyenPhamVi_VaiTro_MaQuyen",
                columnNames = {"vai_tro_id", "ma_quyen"}
        ),
        indexes = @Index(name = "IX_VaiTroQuyenPhamVi_VaiTro", columnList = "vai_tro_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "role")
@EqualsAndHashCode(exclude = "role")
public class RolePermissionScope {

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

    @Enumerated(EnumType.STRING)
    @Column(name = "pham_vi", nullable = false, length = 40)
    private DataScope dataScope;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
