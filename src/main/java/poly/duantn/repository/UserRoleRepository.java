package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.UserRole;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    List<UserRole> findByUserId(UUID userId);

    /**
     * Vai trò còn hiệu lực của người dùng: trong khoảng hiệu lực, chưa thu hồi,
     * vai trò đang hoạt động.
     */
    @Query("""
            select ur from UserRole ur
            join fetch ur.role r
            where ur.user.id = :userId
              and ur.validFrom <= :now
              and (ur.validTo is null or ur.validTo >= :now)
              and ur.revokedAt is null
              and r.active = true
            """)
    List<UserRole> findActiveByUserId(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

    @Query("""
            select count(ur) from UserRole ur
            where ur.role.id = :roleId
              and ur.revokedAt is null
              and ur.user.status = poly.duantn.entity.enums.UserStatus.ACTIVE
              and (ur.validFrom is null or ur.validFrom <= CURRENT_TIMESTAMP)
              and (ur.validTo is null or ur.validTo >= CURRENT_TIMESTAMP)
            """)
    long countActiveByRoleId(@Param("roleId") UUID roleId);

    /**
     * Danh sách ID người dùng đang giữ vai trò còn hiệu lực theo mã vai trò
     * (dùng để lọc nhân viên giao hàng theo mã vai trò SHIPPER hoặc kiểm tra OWNER đang hoạt động).
     */
    @Query("""
            select distinct ur.user.id from UserRole ur
            where ur.role.code = :roleCode
              and ur.role.active = true
              and ur.revokedAt is null
              and ur.user.status = poly.duantn.entity.enums.UserStatus.ACTIVE
              and (ur.validFrom is null or ur.validFrom <= :now)
              and (ur.validTo is null or ur.validTo >= :now)
            """)
    List<UUID> findActiveUserIdsByRoleCode(@Param("roleCode") String roleCode, @Param("now") LocalDateTime now);

    boolean existsByUserIdAndRoleIdAndRevokedAtIsNull(UUID userId, UUID roleId);

    boolean existsByRoleId(UUID roleId);

    boolean existsByRoleIdAndRevokedAtIsNull(UUID roleId);

    List<UserRole> findByUserIdAndRevokedAtIsNull(UUID userId);
}
