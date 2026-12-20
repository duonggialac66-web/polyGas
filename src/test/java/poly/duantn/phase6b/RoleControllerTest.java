package poly.duantn.phase6b;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import poly.duantn.controller.RoleController;
import poly.duantn.dto.RoleRequest;
import poly.duantn.dto.UserRoleRequest;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.*;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.PermissionBroadcastService;
import poly.duantn.service.UserService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Phase 6B - P6B-7: Kiểm thử API quản trị vai trò (P6B-5).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoleControllerTest {

    @Mock private RoleDefinitionRepository roleDefinitionRepository;
    @Mock private RolePermissionRepository rolePermissionRepository;
    @Mock private RolePermissionScopeRepository rolePermissionScopeRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private PermissionBroadcastService permissionBroadcastService;
    @Mock private UserService userService;

    @InjectMocks private RoleController controller;

    private UsernamePasswordAuthenticationToken auth(String... authorities) {
        return new UsernamePasswordAuthenticationToken("admin", "n/a",
                java.util.Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList());
    }

    @Test
    @DisplayName("TC-P6B-28: Không tạo được vai trò trùng mã")
    void createDuplicateRoleRejected() {
        when(roleDefinitionRepository.existsByCode("SALES")).thenReturn(true);
        RoleRequest request = RoleRequest.builder().code("sales").name("Bán hàng").build();

        assertThrows(BadRequestException.class, () -> controller.createRole(request));
        verify(roleDefinitionRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P6B-29: Tạo vai trò mới kèm danh sách quyền")
    void createRoleWithPermissions() {
        when(roleDefinitionRepository.existsByCode("SALES_LEAD")).thenReturn(false);
        when(roleDefinitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        RoleRequest request = RoleRequest.builder()
                .code("sales_lead")
                .name("Trưởng nhóm bán hàng")
                .permissions(Set.of(PermissionCode.SALES_ORDER_VIEW, PermissionCode.CUSTOMER_VIEW))
                .build();

        var response = controller.createRole(request);

        assertEquals("SALES_LEAD", response.getBody().getData().getCode());
        assertEquals(2, response.getBody().getData().getPermissions().size());
        verify(rolePermissionRepository, times(2)).save(any());
        verify(authorizationService).invalidateAll();
    }

    @Test
    @DisplayName("TC-P6B-30: Không cho đổi mã vai trò hệ thống")
    void cannotChangeSystemRoleCode() {
        UUID roleId = UUID.randomUUID();
        when(roleDefinitionRepository.findById(roleId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(roleId).code("OWNER").systemRole(true).build()));

        RoleRequest request = RoleRequest.builder().code("OWNER_X").name("Đổi mã").build();

        assertThrows(BadRequestException.class, () -> controller.updateRole(roleId, request));
    }

    @Test
    @DisplayName("TC-P6B-31: Gán vai trò gọi revokeSessions và invalidate cache")
    void assignRoleRevokesSessions() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        User user = User.builder().id(userId).username("sales01").build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(roleDefinitionRepository.findById(roleId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(roleId).code("SALES").build()));
        when(userRoleRepository.existsByUserIdAndRoleIdAndRevokedAtIsNull(userId, roleId)).thenReturn(false);
        when(userRoleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserRoleRequest request = UserRoleRequest.builder()
                .roleId(roleId)
                .validFrom(LocalDateTime.now())
                .reason("Bổ sung nhân sự")
                .build();

        controller.assignRoleToUser(userId, request, auth("ROLE_ADMIN", "PERM_ROLE_ASSIGN"));

        verify(authorizationService).invalidate(userId);
        verify(userService).revokeSessions(userId);
    }

    @Test
    @DisplayName("TC-P6B-32: Không gán trùng vai trò đang hoạt động")
    void cannotAssignDuplicateActiveRole() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(
                User.builder().id(userId).username("sales01").build()));
        when(roleDefinitionRepository.findById(roleId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(roleId).code("SALES").build()));
        when(userRoleRepository.existsByUserIdAndRoleIdAndRevokedAtIsNull(userId, roleId)).thenReturn(true);

        UserRoleRequest request = UserRoleRequest.builder().roleId(roleId).build();

        assertThrows(BadRequestException.class,
                () -> controller.assignRoleToUser(userId, request, auth("ROLE_ADMIN")));
    }

    @Test
    @DisplayName("TC-P6B-33: Chỉ OWNER được cấp vai trò OWNER (BR-024)")
    void onlyOwnerCanAssignOwnerRole() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(
                User.builder().id(userId).username("user01").build()));
        when(roleDefinitionRepository.findById(roleId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(roleId).code("OWNER").build()));

        UserRoleRequest request = UserRoleRequest.builder().roleId(roleId).build();

        assertThrows(BadRequestException.class,
                () -> controller.assignRoleToUser(userId, request, auth("ROLE_ADMIN", "PERM_ROLE_ASSIGN")));
    }

    @Test
    @DisplayName("TC-P6B-34: Không thu hồi OWNER cuối cùng (BR-024)")
    void cannotRevokeLastOwner() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        when(roleDefinitionRepository.findById(roleId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(roleId).code("OWNER").build()));
        when(userRoleRepository.countActiveByRoleId(roleId)).thenReturn(1L);

        assertThrows(BadRequestException.class,
                () -> controller.revokeRoleFromUser(userId, roleId, auth("ROLE_OWNER")));
    }

    @Test
    @DisplayName("TC-P6B-35: Thu hồi vai trò thường ghi revokedAt và xóa cache")
    void revokeRegularRole() {
        UUID userId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        RoleDefinition role = RoleDefinition.builder().id(roleId).code("SALES").build();
        UserRole userRole = UserRole.builder().id(UUID.randomUUID()).role(role).build();
        when(roleDefinitionRepository.findById(roleId)).thenReturn(Optional.of(role));
        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of(userRole));
        when(userRoleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        controller.revokeRoleFromUser(userId, roleId, auth("ROLE_ADMIN", "PERM_ROLE_ASSIGN"));

        assertNotNull(userRole.getRevokedAt());
        verify(authorizationService).invalidate(userId);
        verify(userService).revokeSessions(userId);
    }
}
