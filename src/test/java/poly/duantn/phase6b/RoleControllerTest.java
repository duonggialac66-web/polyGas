package poly.duantn.phase6b;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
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
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private UserService userService;
    @Mock private PermissionBroadcastService permissionBroadcastService;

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

        // Chỉ OWNER mới được sửa vai trò OWNER; dù là OWNER vẫn không được đổi mã vai trò hệ thống
        SecurityContextHolder.getContext().setAuthentication(auth("ROLE_OWNER"));
        try {
            assertThrows(BadRequestException.class, () -> controller.updateRole(roleId, request));
        } finally {
            SecurityContextHolder.clearContext();
        }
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
    @DisplayName("TC-P6B-33: ADMIN bị chặn 403 khi gán/thu/sửa vai trò OWNER (BR-024)")
    void onlyOwnerCanAssignOwnerRole() {
        UUID userId = UUID.randomUUID();
        UUID ownerRoleId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(
                User.builder().id(userId).username("user01").build()));
        when(roleDefinitionRepository.findById(ownerRoleId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(ownerRoleId).code("OWNER").systemRole(true).build()));

        UserRoleRequest request = UserRoleRequest.builder().roleId(ownerRoleId).build();

        assertThrows(AccessDeniedException.class,
                () -> controller.assignRoleToUser(userId, request, auth("ROLE_ADMIN", "PERM_ROLE_ASSIGN")));
        assertThrows(AccessDeniedException.class,
                () -> controller.revokeRoleFromUser(userId, ownerRoleId, auth("ROLE_ADMIN", "PERM_ROLE_ASSIGN")));

        SecurityContextHolder.getContext().setAuthentication(auth("ROLE_ADMIN", "PERM_ROLE_UPDATE"));
        try {
            RoleRequest roleUpdateReq = RoleRequest.builder()
                    .code("OWNER")
                    .name("Chủ cửa hàng")
                    .permissions(Set.of(PermissionCode.ROLE_VIEW))
                    .build();
            assertThrows(AccessDeniedException.class, () -> controller.updateRole(ownerRoleId, roleUpdateReq));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("TC-P6B-33b: OWNER không thể gán thêm OWNER thứ 2 cho nhân viên khác")
    void ownerCannotAssignSecondOwner() {
        UUID existingOwnerId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID ownerRoleId = UUID.randomUUID();
        when(userRepository.findById(targetUserId)).thenReturn(Optional.of(
                User.builder().id(targetUserId).username("admin02").build()));
        when(roleDefinitionRepository.findById(ownerRoleId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(ownerRoleId).code("OWNER").build()));
        when(userRoleRepository.existsByUserIdAndRoleIdAndRevokedAtIsNull(targetUserId, ownerRoleId)).thenReturn(false);
        when(userRoleRepository.findActiveUserIdsByRoleCode(eq("OWNER"), any(LocalDateTime.class)))
                .thenReturn(List.of(existingOwnerId));

        UserRoleRequest request = UserRoleRequest.builder().roleId(ownerRoleId).build();

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> controller.assignRoleToUser(targetUserId, request, auth("ROLE_OWNER")));
        assertTrue(ex.getMessage().contains("duy nhất 1"));
        verify(userRoleRepository, never()).save(any());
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

    @Test
    @DisplayName("TC-P6B-36: Chỉ OWNER được xóa/ngừng hoạt động vai trò tùy chỉnh; chặn ADMIN (403), chặn vai trò hệ thống và vai trò đang gán active (400)")
    void deleteOrDeactivateCustomRoleGuards() {
        UUID customId = UUID.randomUUID();
        RoleDefinition customRole = RoleDefinition.builder()
                .id(customId).code("WAREHOUSE_MANAGER").name("Quản lý kho").systemRole(false).active(true).build();
        when(roleDefinitionRepository.findById(customId)).thenReturn(Optional.of(customRole));

        // 1. ADMIN không phải OWNER -> 403 AccessDeniedException
        assertThrows(AccessDeniedException.class,
                () -> controller.deleteRole(customId, auth("ROLE_ADMIN", "PERM_ROLE_UPDATE")));
        assertThrows(AccessDeniedException.class,
                () -> controller.deactivateRole(customId, auth("ROLE_ADMIN", "PERM_ROLE_UPDATE")));

        // 2. Vai trò hệ thống -> 400 BadRequestException
        UUID sysId = UUID.randomUUID();
        when(roleDefinitionRepository.findById(sysId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(sysId).code("CSKH").name("CSKH").systemRole(true).build()));
        assertThrows(BadRequestException.class,
                () -> controller.deleteRole(sysId, auth("ROLE_OWNER")));

        // 3. Vai trò tùy chỉnh đang gán cho user hoạt động -> 400 BadRequestException
        when(userRoleRepository.countActiveByRoleId(customId)).thenReturn(1L);
        assertThrows(BadRequestException.class,
                () -> controller.deleteRole(customId, auth("ROLE_OWNER")));
        verify(roleDefinitionRepository, never()).delete(any());
    }

    @Test
    @DisplayName("TC-P6B-37: Soft-delete nếu vai trò tùy chỉnh có lịch sử audit/gán cũ; hard-delete khi chưa phát sinh liên kết")
    void softDeleteWithHistoryAndHardDeleteWhenClean() {
        // Case A: Có lịch sử gán cũ hoặc audit -> soft-delete (active = false)
        UUID historyRoleId = UUID.randomUUID();
        RoleDefinition historyRole = RoleDefinition.builder()
                .id(historyRoleId).code("TEMP_QA").name("Kiểm thử").systemRole(false).active(true).build();
        when(roleDefinitionRepository.findById(historyRoleId)).thenReturn(Optional.of(historyRole));
        when(userRoleRepository.countActiveByRoleId(historyRoleId)).thenReturn(0L);
        when(userRoleRepository.existsByRoleId(historyRoleId)).thenReturn(true);

        var softRes = controller.deactivateRole(historyRoleId, auth("ROLE_OWNER"));
        assertFalse(historyRole.isActive());
        assertEquals("DEACTIVATED", softRes.getBody().getData().get("action"));
        verify(roleDefinitionRepository).save(historyRole);
        verify(roleDefinitionRepository, never()).delete(historyRole);
        verify(authorizationService).invalidateAll();
        verify(permissionBroadcastService).broadcastPermissionUpdateToAll();

        // Case B: Chưa từng có UserRole / AuditLog / Scope -> hard-delete
        UUID cleanRoleId = UUID.randomUUID();
        RoleDefinition cleanRole = RoleDefinition.builder()
                .id(cleanRoleId).code("BRAND_NEW").name("Vai trò nháp").systemRole(false).active(true).build();
        when(roleDefinitionRepository.findById(cleanRoleId)).thenReturn(Optional.of(cleanRole));
        when(userRoleRepository.countActiveByRoleId(cleanRoleId)).thenReturn(0L);
        when(userRoleRepository.existsByRoleId(cleanRoleId)).thenReturn(false);
        when(auditLogRepository.existsByEntityTypeAndEntityId("RoleDefinition", cleanRoleId)).thenReturn(false);
        when(rolePermissionScopeRepository.findByRoleId(cleanRoleId)).thenReturn(List.of());

        var hardRes = controller.deleteRole(cleanRoleId, auth("ROLE_OWNER"));
        assertEquals("DELETED", hardRes.getBody().getData().get("action"));
        verify(rolePermissionRepository).deleteByRoleId(cleanRoleId);
        verify(roleDefinitionRepository).delete(cleanRole);
    }

    @Test
    @DisplayName("TC-P6B-38: ADMIN bị chặn 403 khi tạo/sửa shadow role chứa quyền nhạy cảm, full quyền OWNER hoặc mã mạo danh OWNER")
    void adminCannotCreateOrEscalateShadowRole() {
        UUID customRoleId = UUID.randomUUID();
        RoleDefinition customRole = RoleDefinition.builder()
                .id(customRoleId).code("WAREHOUSE_SUP").name("Giám sát kho").systemRole(false).active(true).build();
        when(roleDefinitionRepository.findById(customRoleId)).thenReturn(Optional.of(customRole));

        UUID adminSysId = UUID.randomUUID();
        when(roleDefinitionRepository.findById(adminSysId)).thenReturn(Optional.of(
                RoleDefinition.builder().id(adminSysId).code("ADMIN").name("Quản trị").systemRole(true).build()));

        SecurityContextHolder.getContext().setAuthentication(
                auth("ROLE_ADMIN", "PERM_ROLE_CREATE", "PERM_ROLE_UPDATE"));
        try {
            // 1. ADMIN cố tạo role mới có quyền nhạy cảm ROLE_ASSIGN hoặc USER_DISABLE -> 403
            RoleRequest assignEscReq = RoleRequest.builder()
                    .code("SHADOW_ADMIN")
                    .name("Bóng ma")
                    .permissions(Set.of(PermissionCode.DASHBOARD_VIEW, PermissionCode.ROLE_ASSIGN))
                    .build();
            assertThrows(AccessDeniedException.class, () -> controller.createRole(assignEscReq));

            RoleRequest fullOwnerPermsReq = RoleRequest.builder()
                    .code("SUPER_STAFF")
                    .name("Full quyền")
                    .permissions(java.util.EnumSet.allOf(PermissionCode.class))
                    .build();
            assertThrows(AccessDeniedException.class, () -> controller.createRole(fullOwnerPermsReq));

            // 2. ADMIN cố tạo mã mạo danh OWNER -> 403
            RoleRequest impersonateReq = RoleRequest.builder()
                    .code("OWNER_BACKUP")
                    .name("Chủ dự phòng")
                    .permissions(Set.of(PermissionCode.DASHBOARD_VIEW))
                    .build();
            assertThrows(AccessDeniedException.class, () -> controller.createRole(impersonateReq));

            // 3. ADMIN cố sửa role tùy chỉnh để nhồi quyền nhạy cảm (ROLE_CREATE / USER_DISABLE) -> 403
            RoleRequest updateEscReq = RoleRequest.builder()
                    .code("WAREHOUSE_SUP")
                    .name("Giám sát kho")
                    .permissions(Set.of(PermissionCode.INVENTORY_VIEW, PermissionCode.USER_DISABLE))
                    .build();
            assertThrows(AccessDeniedException.class, () -> controller.updateRole(customRoleId, updateEscReq));

            // 4. ADMIN cố sửa trực tiếp vai trò hệ thống ADMIN -> 403
            RoleRequest editAdminReq = RoleRequest.builder()
                    .code("ADMIN")
                    .name("Quản trị")
                    .permissions(Set.of(PermissionCode.DASHBOARD_VIEW))
                    .build();
            assertThrows(AccessDeniedException.class, () -> controller.updateRole(adminSysId, editAdminReq));

            verify(roleDefinitionRepository, never()).save(any());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("TC-P6B-39: OWNER vẫn tạo/sửa vai trò tùy chỉnh bình thường; ADMIN vẫn tạo/sửa được vai trò nghiệp vụ không nhạy cảm")
    void ownerAndNonEscalatingCustomRolesWorkNormally() {
        when(roleDefinitionRepository.existsByCode("CSKH_LEAD")).thenReturn(false);
        when(roleDefinitionRepository.save(any())).thenAnswer(inv -> {
            RoleDefinition r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });

        // 1. OWNER tạo được vai trò tùy chỉnh kể cả có quyền quản trị
        SecurityContextHolder.getContext().setAuthentication(auth("ROLE_OWNER"));
        try {
            RoleRequest ownerCustomReq = RoleRequest.builder()
                    .code("CSKH_LEAD")
                    .name("Trưởng ca CSKH")
                    .permissions(Set.of(PermissionCode.SALES_ORDER_VIEW, PermissionCode.USER_DISABLE))
                    .build();
            var created = controller.createRole(ownerCustomReq);
            assertEquals("CSKH_LEAD", created.getBody().getData().getCode());

            UUID editId = created.getBody().getData().getId();
            when(roleDefinitionRepository.findById(editId)).thenReturn(Optional.of(
                    RoleDefinition.builder().id(editId).code("CSKH_LEAD").name("Trưởng ca CSKH").systemRole(false).build()));
            when(rolePermissionRepository.findByRoleId(editId)).thenReturn(List.of());

            var updated = controller.updateRole(editId, RoleRequest.builder()
                    .code("CSKH_LEAD")
                    .name("Trưởng ca CSKH v2")
                    .permissions(Set.of(PermissionCode.SALES_ORDER_VIEW, PermissionCode.ROLE_VIEW))
                    .build());
            assertEquals("Trưởng ca CSKH v2", updated.getBody().getData().getName());
        } finally {
            SecurityContextHolder.clearContext();
        }

        // 2. ADMIN vẫn tạo được vai trò nghiệp vụ thuần túy (không chứa quyền nhạy cảm)
        when(roleDefinitionRepository.existsByCode("DELIVERY_SUP")).thenReturn(false);
        SecurityContextHolder.getContext().setAuthentication(auth("ROLE_ADMIN", "PERM_ROLE_CREATE"));
        try {
            RoleRequest normalReq = RoleRequest.builder()
                    .code("DELIVERY_SUP")
                    .name("Điều phối giao hàng")
                    .permissions(Set.of(PermissionCode.DELIVERY_ASSIGN, PermissionCode.SALES_ORDER_VIEW))
                    .build();
            var createdByAdmin = controller.createRole(normalReq);
            assertEquals("DELIVERY_SUP", createdByAdmin.getBody().getData().getCode());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
