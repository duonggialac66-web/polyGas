package poly.duantn.phase6a;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.RolePermission;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.repository.RolePermissionRepository;
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.service.impl.AuthorizationServiceImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 6A - P6A-7: Kiểm tra {@link AuthorizationServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthorizationServiceImplTest {

    @Mock private UserRoleRepository userRoleRepository;
    @Mock private RolePermissionRepository rolePermissionRepository;

    private AuthorizationServiceImpl service;

    private UUID userId;
    private RoleDefinition salesRole;
    private RoleDefinition warehouseRole;

    @BeforeEach
    void setUp() {
        service = new AuthorizationServiceImpl(userRoleRepository, rolePermissionRepository);

        userId = UUID.randomUUID();
        User user = User.builder().id(userId).username("nhanvien").build();

        salesRole = RoleDefinition.builder()
                .id(UUID.randomUUID()).code("SALES").name("Bán hàng").active(true).build();
        warehouseRole = RoleDefinition.builder()
                .id(UUID.randomUUID()).code("WAREHOUSE").name("Thủ kho").active(true).build();

        UserRole salesAssignment = UserRole.builder()
                .id(UUID.randomUUID()).user(user).role(salesRole)
                .validFrom(LocalDateTime.now().minusDays(1)).build();
        UserRole warehouseAssignment = UserRole.builder()
                .id(UUID.randomUUID()).user(user).role(warehouseRole)
                .validFrom(LocalDateTime.now().minusDays(1)).build();

        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of(salesAssignment, warehouseAssignment));
        when(rolePermissionRepository.findByRoleIdIn(anyCollection()))
                .thenReturn(List.of(
                        RolePermission.builder().role(salesRole)
                                .permissionCode(PermissionCode.CUSTOMER_CREATE).build(),
                        RolePermission.builder().role(warehouseRole)
                                .permissionCode(PermissionCode.INVENTORY_VIEW).build()));
    }

    @Test
    @DisplayName("TC-P6A-7-08: Hợp quyền từ tất cả vai trò còn hiệu lực")
    void mergesPermissionsFromAllActiveRoles() {
        Set<PermissionCode> permissions = service.getPermissions(userId);

        assertEquals(2, permissions.size());
        assertTrue(permissions.contains(PermissionCode.CUSTOMER_CREATE));
        assertTrue(permissions.contains(PermissionCode.INVENTORY_VIEW));
        assertTrue(service.has(userId, PermissionCode.INVENTORY_VIEW));
        assertFalse(service.has(userId, PermissionCode.COD_RECONCILE));
    }

    @Test
    @DisplayName("TC-P6A-7-09: Authority gồm ROLE_* của vai trò và PERM_* của quyền")
    void buildsRoleAndPermissionAuthorities() {
        Set<String> authorities = service.getAuthorityStrings(userId);

        assertTrue(authorities.contains("ROLE_SALES"));
        assertTrue(authorities.contains("ROLE_WAREHOUSE"));
        assertTrue(authorities.contains("PERM_CUSTOMER_CREATE"));
        assertTrue(authorities.contains("PERM_INVENTORY_VIEW"));
        assertEquals(Set.of("SALES", "WAREHOUSE"), service.getRoleCodes(userId));
        assertEquals("Bán hàng", service.getRoleDisplayMap(userId).get("SALES"));
        assertEquals("Thủ kho", service.getRoleDisplayMap(userId).get("WAREHOUSE"));
    }

    @Test
    @DisplayName("TC-P6A-7-10: Kết quả được cache, không truy vấn lại trong TTL")
    void cachesResolvedPermissions() {
        service.getPermissions(userId);
        service.getPermissions(userId);
        service.has(userId, PermissionCode.INVENTORY_VIEW);
        service.getRoleCodes(userId);

        verify(userRoleRepository, times(1)).findActiveByUserId(eq(userId), any(LocalDateTime.class));
        verify(rolePermissionRepository, times(1)).findByRoleIdIn(anyCollection());
    }

    @Test
    @DisplayName("TC-P6A-7-11: invalidate xóa cache và buộc nạp lại")
    void invalidateForcesReload() {
        service.getPermissions(userId);
        service.invalidate(userId);
        service.getPermissions(userId);

        verify(userRoleRepository, times(2)).findActiveByUserId(eq(userId), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("TC-P6A-7-12: Người dùng không có vai trò hiệu lực có tập quyền rỗng")
    void noActiveRoleYieldsEmptyPermissions() {
        UUID otherUser = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(eq(otherUser), any(LocalDateTime.class)))
                .thenReturn(List.of());

        assertTrue(service.getPermissions(otherUser).isEmpty());
        assertTrue(service.getAuthorityStrings(otherUser).isEmpty());
    }

    @Test
    @DisplayName("TC-P6A-7-13: userId null không ném lỗi, trả tập rỗng")
    void nullUserIdIsSafe() {
        assertTrue(service.getPermissions(null).isEmpty());
        assertTrue(service.getAuthorityStrings(null).isEmpty());
        assertFalse(service.has(null, PermissionCode.CUSTOMER_VIEW));
    }
}
