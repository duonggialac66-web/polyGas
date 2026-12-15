package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.RolePermission;
import poly.duantn.entity.enums.PermissionCode;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {

    List<RolePermission> findByRoleId(UUID roleId);

    List<RolePermission> findByRoleIdIn(Collection<UUID> roleIds);

    boolean existsByRoleIdAndPermissionCode(UUID roleId, PermissionCode permissionCode);

    @Modifying
    @Query("delete from RolePermission rp where rp.role.id = :roleId")
    void deleteByRoleId(@Param("roleId") UUID roleId);
}
