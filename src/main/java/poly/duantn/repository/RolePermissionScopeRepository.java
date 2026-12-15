package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.RolePermissionScope;
import poly.duantn.entity.enums.PermissionCode;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface RolePermissionScopeRepository extends JpaRepository<RolePermissionScope, UUID> {

    List<RolePermissionScope> findByRoleId(UUID roleId);

    List<RolePermissionScope> findByRoleIdIn(Collection<UUID> roleIds);

    List<RolePermissionScope> findByRoleIdInAndPermissionCode(Collection<UUID> roleIds,
                                                              PermissionCode permissionCode);

    boolean existsByRoleIdAndPermissionCode(UUID roleId, PermissionCode permissionCode);

    @Modifying
    @Query("delete from RolePermissionScope s where s.role.id = :roleId")
    void deleteByRoleId(@Param("roleId") UUID roleId);
}
