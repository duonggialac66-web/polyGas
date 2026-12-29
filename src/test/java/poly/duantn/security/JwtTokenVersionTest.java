package poly.duantn.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuthorizationService;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 6A - P6A-4 / P6A-7: {@link JwtAuthenticationFilter} nạp quyền
 * {@code PERM_*} từ DB và chặn token đã bị thu hồi qua {@code tokenVersion}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JwtTokenVersionTest {

    private static final String SECRET =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Mock private UserRepository userRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private FilterChain filterChain;

    private JwtUtil jwtUtil;
    private JwtAuthenticationFilter filter;
    private User user;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secretKey", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration", 86_400_000L);

        AuthCookieService cookieService = new AuthCookieService();
        ReflectionTestUtils.setField(cookieService, "cookieName", "access_token");
        ReflectionTestUtils.setField(cookieService, "cookieSecure", false);
        ReflectionTestUtils.setField(cookieService, "jwtExpirationMs", 86_400_000L);

        filter = new JwtAuthenticationFilter(jwtUtil, userRepository, cookieService, authorizationService);

        user = User.builder()
                .id(UUID.randomUUID())
                .username("shipper01")
                .password("hash")
                .role(Role.EMPLOYEE)
                .status(UserStatus.ACTIVE)
                .tokenVersion(0)
                .build();
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(user));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest requestWith(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/inventories");
        request.setServletPath("/api/v1/inventories");
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    private void runFilter(String token) throws Exception {
        filter.doFilterInternal(requestWith(token), new MockHttpServletResponse(), filterChain);
    }

    @Test
    @DisplayName("TC-P6A-7-22: Token thiếu claim tokenVersion vẫn được chấp nhận (tương thích ngược)")
    void missingTokenVersionAccepted() throws Exception {
        String token = jwtUtil.generateToken(Map.of("roles", "EMPLOYEE"), "shipper01");
        when(authorizationService.getAuthorityStrings(user.getId()))
                .thenReturn(Set.of("ROLE_EMPLOYEE", "PERM_DELIVERY_RESULT_UPDATE"));

        runFilter(token);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("shipper01", SecurityContextHolder.getContext().getAuthentication().getName());
    }

    @Test
    @DisplayName("TC-P6A-7-23: Token có tokenVersion bằng hiện tại được chấp nhận")
    void currentTokenVersionAccepted() throws Exception {
        user.setTokenVersion(3);
        String token = jwtUtil.generateToken(
                Map.of("roles", "EMPLOYEE", "tokenVersion", 3), "shipper01");
        when(authorizationService.getAuthorityStrings(user.getId())).thenReturn(Set.of());

        runFilter(token);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("TC-P6A-7-24: Token có tokenVersion cũ hơn bị từ chối (đã thu hồi phiên)")
    void staleTokenVersionRejected() throws Exception {
        user.setTokenVersion(5);
        String token = jwtUtil.generateToken(
                Map.of("roles", "EMPLOYEE", "tokenVersion", 4), "shipper01");

        runFilter(token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(authorizationService, never()).getAuthorityStrings(any());
    }

    @Test
    @DisplayName("TC-P6A-7-25: Filter bổ sung PERM_* từ DB vào SecurityContext")
    void loadsPermissionAuthorities() throws Exception {
        String token = jwtUtil.generateToken(
                Map.of("roles", "EMPLOYEE", "tokenVersion", 0), "shipper01");
        when(authorizationService.getAuthorityStrings(user.getId()))
                .thenReturn(Set.of("ROLE_SHIPPER", "PERM_DELIVERY_RESULT_UPDATE",
                        "PERM_PAYMENT_RECORD"));

        runFilter(token);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());
        assertTrue(authorities.contains("PERM_DELIVERY_RESULT_UPDATE"));
        assertTrue(authorities.contains("PERM_PAYMENT_RECORD"));
        assertTrue(authorities.contains("ROLE_SHIPPER"));
        assertFalse(authorities.contains("ROLE_EMPLOYEE"),
                "Quyền lấy duy nhất từ RBAC DB, không trộn role legacy từ token khi đã có quyền RBAC");
    }

    @Test
    @DisplayName("TC-P6A-7-26: Tài khoản INACTIVE không được xác thực")
    void inactiveUserNotAuthenticated() throws Exception {
        user.setStatus(UserStatus.INACTIVE);
        String token = jwtUtil.generateToken(Map.of("roles", "EMPLOYEE"), "shipper01");
        when(authorizationService.getAuthorityStrings(user.getId())).thenReturn(Set.of());

        runFilter(token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("TC-P6A-7-27: Token rỗng/không có Bearer thì bỏ qua xác thực")
    void noTokenSkipsAuthentication() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/inventories");
        request.setServletPath("/api/v1/inventories");

        filter.doFilterInternal(request, new MockHttpServletResponse(), filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(any(), any());
    }
}
