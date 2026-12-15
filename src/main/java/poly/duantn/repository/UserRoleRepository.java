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
            """)
    long countActiveByRoleId(@Param("roleId") UUID roleId);

    boolean existsByUserIdAndRoleIdAndRevokedAtIsNull(UUID userId, UUID roleId);

    List<UserRole> findByUserIdAndRevokedAtIsNull(UUID userId);
}
