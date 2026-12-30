package poly.duantn.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import poly.duantn.aspect.PermissionAspect;
import poly.duantn.config.DataInitializer;
import poly.duantn.controller.AuditLogController;
import poly.duantn.controller.InventoryLogController;
import poly.duantn.dto.AuditLogResponse;
import poly.duantn.dto.InventoryLogFilterRequest;
import poly.duantn.dto.InventoryTransactionResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuditLogService;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.InventoryLogService;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Kiểm thử phân quyền chỉ đọc Nhật ký kiểm toán (GET /api/v1/audit-logs)
 * và quyền xem Lịch sử kho cho ACCOUNTANT.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuditLogAuthorizationTest {

    @Mock private AuditLogService auditLogService;
    @Mock private InventoryLogService inventoryLogService;
    @Mock private AuthorizationService authorizationService;
    @Mock private UserRepository userRepository;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @SuppressWarnings("unchecked")
    private Set<PermissionCode> defaultPerms(String roleCode) {
        DataInitializer initializer = Mockito.mock(DataInitializer.class, Mockito.CALLS_REAL_METHODS);
        return ReflectionTestUtils.invokeMethod(initializer, "defaultPermissionsFor", roleCode);
    }

    private AuditLogController proxiedAuditControllerForRole(String username, String roleCode, Role legacyRole) {
        UUID userId = UUID.randomUUID();
        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(User.builder().id(userId).username(username).role(legacyRole).build()));
        when(authorizationService.getRoleCodes(userId)).thenReturn(Set.of(roleCode));

        Set<PermissionCode> perms = defaultPerms(roleCode);
        when(authorizationService.has(eq(userId), any(PermissionCode.class)))
                .thenAnswer(inv -> perms.contains(inv.getArgument(1)));

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "n/a",
                        List.of(new SimpleGrantedAuthority("ROLE_" + roleCode))));

        when(auditLogService.searchPaged(any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.<AuditLogResponse>builder()
                        .content(List.of())
                        .page(0).size(20).totalElements(0).totalPages(0)
                        .build());

        AspectJProxyFactory factory = new AspectJProxyFactory(new AuditLogController(auditLogService));
        factory.addAspect(new PermissionAspect(authorizationService, userRepository));
        return factory.getProxy();
    }

    @Test
    @DisplayName("OWNER, ADMIN, ACCOUNTANT gọi được GET /api/v1/audit-logs")
    void allowedRolesCanViewAuditLogs() {
        for (String role : List.of("OWNER", "ADMIN", "ACCOUNTANT")) {
            AuditLogController controller = proxiedAuditControllerForRole(
                    role.toLowerCase(), role, "ADMIN".equals(role) || "OWNER".equals(role) ? Role.ADMIN : Role.EMPLOYEE);
            var res = controller.searchAuditLogs(null, null, null, null, null, null, null, 0, 20);
            assertEquals(200, res.getStatusCode().value(), role + " phải gọi được audit logs");
        }
    }

    @Test
    @DisplayName("CSKH, SHIPPER, CUSTOMER bị từ chối 403 (AccessDeniedException) khi xem audit logs")
    void disallowedRolesReceive403OnAuditLogs() {
        assertThrows(AccessDeniedException.class, () ->
                proxiedAuditControllerForRole("cskh01", "CSKH", Role.EMPLOYEE)
                        .searchAuditLogs(null, null, null, null, null, null, null, 0, 20));

        assertThrows(AccessDeniedException.class, () ->
                proxiedAuditControllerForRole("shipper01", "SHIPPER", Role.EMPLOYEE)
                        .searchAuditLogs(null, null, null, null, null, null, null, 0, 20));

        assertThrows(AccessDeniedException.class, () ->
                proxiedAuditControllerForRole("customer01", "CUSTOMER", Role.CUSTOMER)
                        .searchAuditLogs(null, null, null, null, null, null, null, 0, 20));
    }

    @Test
    @DisplayName("ACCOUNTANT gọi được GET /api/v1/inventory/transactions (INVENTORY_HISTORY_VIEW)")
    void accountantCanViewInventoryHistory() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findByUsername("accountant01"))
                .thenReturn(Optional.of(User.builder().id(userId).username("accountant01").role(Role.EMPLOYEE).build()));
        when(authorizationService.getRoleCodes(userId)).thenReturn(Set.of("ACCOUNTANT"));
        Set<PermissionCode> perms = defaultPerms("ACCOUNTANT");
        when(authorizationService.has(eq(userId), any(PermissionCode.class)))
                .thenAnswer(inv -> perms.contains(inv.getArgument(1)));

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("accountant01", "n/a",
                        List.of(new SimpleGrantedAuthority("ROLE_ACCOUNTANT"))));

        when(inventoryLogService.search(any(InventoryLogFilterRequest.class)))
                .thenReturn(PageResponse.<InventoryTransactionResponse>builder()
                        .content(List.of())
                        .page(0).size(20).totalElements(0).totalPages(0)
                        .build());

        AspectJProxyFactory factory = new AspectJProxyFactory(new InventoryLogController(inventoryLogService));
        factory.addAspect(new PermissionAspect(authorizationService, userRepository));
        InventoryLogController proxy = factory.getProxy();

        var res = proxy.search(new InventoryLogFilterRequest());
        assertEquals(200, res.getStatusCode().value());
    }

    @Test
    @DisplayName("AuditLogController chỉ đọc: không tồn tại POST/PUT/PATCH/DELETE")
    void auditLogControllerIsStrictlyReadOnly() {
        for (Method m : AuditLogController.class.getDeclaredMethods()) {
            assertNull(m.getAnnotation(PostMapping.class), m.getName() + " không được phép POST");
            assertNull(m.getAnnotation(PutMapping.class), m.getName() + " không được phép PUT");
            assertNull(m.getAnnotation(PatchMapping.class), m.getName() + " không được phép PATCH");
            assertNull(m.getAnnotation(DeleteMapping.class), m.getName() + " không được phép DELETE");
        }
    }
}
