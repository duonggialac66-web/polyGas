package poly.duantn.phase6a;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import poly.duantn.aspect.PermissionAspect;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 6A - P6A-7: Kiểm tra {@link PermissionAspect}.
 *
 * <p>Xác nhận: OWNER luôn qua; quyền đúng thì qua; thiếu quyền ném
 * {@link AccessDeniedException}; logic AND/OR hoạt động đúng; chưa xác thực bị chặn.</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PermissionAspectTest {

    @Mock private AuthorizationService authorizationService;
    @Mock private UserRepository userRepository;
    @Mock private ProceedingJoinPoint joinPoint;
    @Mock private Signature signature;

    private PermissionAspect aspect;
    private User user;

    /** Fixture giữ annotation thật để aspect đọc đúng metadata. */
    static class Fixture {
        @RequirePermission(PermissionCode.CUSTOMER_CREATE)
        void single() {
        }

        @RequirePermission(value = {PermissionCode.COD_VIEW, PermissionCode.COD_RECONCILE},
                logical = RequirePermission.Logical.OR)
        void anyOf() {
        }

        @RequirePermission(value = {PermissionCode.COD_VIEW, PermissionCode.COD_RECONCILE})
        void allOf() {
        }
    }

    @BeforeEach
    void setUp() throws Throwable {
        SecurityContextHolder.clearContext();
        aspect = new PermissionAspect(authorizationService, userRepository);

        user = User.builder()
                .id(UUID.randomUUID())
                .username("nhanvien")
                .password("hash")
                .build();

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.of(user));
        when(authorizationService.getRoleCodes(any())).thenReturn(Collections.emptySet());
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("fixture.single()");
        when(joinPoint.proceed()).thenReturn("OK");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String username) {
        UserDetails principal = org.springframework.security.core.userdetails.User.builder()
                .username(username)
                .password("hash")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")))
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private RequirePermission annotation(String method) throws NoSuchMethodException {
        return Fixture.class.getDeclaredMethod(method).getAnnotation(RequirePermission.class);
    }

    @Test
    @DisplayName("TC-P6A-7-01: OWNER luôn được phép, không phụ thuộc catalog")
    void ownerAlwaysAllowed() throws Throwable {
        when(authorizationService.getRoleCodes(user.getId())).thenReturn(Set.of("OWNER"));
        when(authorizationService.has(any(), any())).thenReturn(false);
        authenticateAs("nhanvien");

        Object result = aspect.checkMethodPermission(joinPoint, annotation("single"));

        assertEquals("OK", result);
        verify(joinPoint).proceed();
    }

    @Test
    @DisplayName("TC-P6A-7-02: Người dùng có đúng quyền thì được đi tiếp")
    void userWithPermissionAllowed() throws Throwable {
        when(authorizationService.has(user.getId(), PermissionCode.CUSTOMER_CREATE)).thenReturn(true);
        authenticateAs("nhanvien");

        Object result = aspect.checkMethodPermission(joinPoint, annotation("single"));

        assertEquals("OK", result);
        verify(joinPoint).proceed();
    }

    @Test
    @DisplayName("TC-P6A-7-03: Thiếu quyền bị chặn 403, không gọi handler")
    void userWithoutPermissionDenied() throws Throwable {
        when(authorizationService.has(any(), any())).thenReturn(false);
        authenticateAs("nhanvien");

        assertThrows(AccessDeniedException.class,
                () -> aspect.checkMethodPermission(joinPoint, annotation("single")));
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("TC-P6A-7-04: logical = OR chỉ cần một quyền trong danh sách")
    void orLogicalPassesWhenOnePresent() throws Throwable {
        when(authorizationService.has(user.getId(), PermissionCode.COD_VIEW)).thenReturn(false);
        when(authorizationService.has(user.getId(), PermissionCode.COD_RECONCILE)).thenReturn(true);
        authenticateAs("nhanvien");

        Object result = aspect.checkMethodPermission(joinPoint, annotation("anyOf"));

        assertEquals("OK", result);
        verify(joinPoint).proceed();
    }

    @Test
    @DisplayName("TC-P6A-7-05: logical = AND mặc định đòi đủ mọi quyền")
    void andLogicalRequiresAll() throws Throwable {
        when(authorizationService.has(user.getId(), PermissionCode.COD_VIEW)).thenReturn(true);
        when(authorizationService.has(user.getId(), PermissionCode.COD_RECONCILE)).thenReturn(false);
        authenticateAs("nhanvien");

        assertThrows(AccessDeniedException.class,
                () -> aspect.checkMethodPermission(joinPoint, annotation("allOf")));
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("TC-P6A-7-06: Chưa xác thực bị chặn")
    void unauthenticatedDenied() throws Throwable {
        assertThrows(AccessDeniedException.class,
                () -> aspect.checkMethodPermission(joinPoint, annotation("single")));
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("TC-P6A-7-07: Tài khoản không tồn tại trong DB bị chặn")
    void unknownUserDenied() {
        when(userRepository.findByUsername("nhanvien")).thenReturn(Optional.empty());
        authenticateAs("nhanvien");

        assertThrows(AccessDeniedException.class,
                () -> aspect.checkMethodPermission(joinPoint, annotation("single")));
    }
}
