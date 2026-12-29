package poly.duantn.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import poly.duantn.controller.AuthController;
import poly.duantn.controller.PublicCatalogController;
import poly.duantn.dto.*;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.CustomerRegistrationService;
import poly.duantn.service.PublicCatalogService;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthCookieSecurityTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private CustomerRegistrationService customerRegistrationService;
    @Mock private PublicCatalogService publicCatalogService;
    @Mock private FilterChain filterChain;
    @Mock private poly.duantn.service.AuthorizationService authorizationService;

    private JwtUtil jwtUtil;
    private AuthCookieService authCookieService;
    private JwtAuthenticationFilter jwtFilter;
    private AuthController authController;
    private PublicCatalogController publicCatalogController;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secretKey", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration", 86400000L);

        authCookieService = new AuthCookieService();
        ReflectionTestUtils.setField(authCookieService, "cookieName", "access_token");
        ReflectionTestUtils.setField(authCookieService, "cookieSecure", false);
        ReflectionTestUtils.setField(authCookieService, "sameSite", "Lax");
        ReflectionTestUtils.setField(authCookieService, "jwtExpirationMs", 86400000L);

        jwtFilter = new JwtAuthenticationFilter(jwtUtil, userRepository, authCookieService, authorizationService);
        authController = new AuthController(userRepository, passwordEncoder, jwtUtil, customerRegistrationService, authCookieService, authorizationService);
        publicCatalogController = new PublicCatalogController(publicCatalogService, customerRegistrationService, authCookieService);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("TC-COOKIE-01: AuthCookieService tạo HttpOnly cookie đúng thuộc tính và xóa với Max-Age=0")
    void testAuthCookieAttributes() {
        ResponseCookie loginCookie = authCookieService.buildLoginCookie("jwt-abc");
        String header = loginCookie.toString();
        assertTrue(header.contains("access_token=jwt-abc"));
        assertTrue(header.contains("HttpOnly"));
        assertTrue(header.contains("Path=/"));
        assertTrue(header.contains("SameSite=Lax"));
        assertTrue(header.contains("Max-Age=86400"));
        assertFalse(header.contains("; Secure"));

        ResponseCookie logoutCookie = authCookieService.buildLogoutCookie();
        assertTrue(logoutCookie.toString().contains("Max-Age=0"));
        assertTrue(logoutCookie.toString().contains("HttpOnly"));
    }

    @Test
    @DisplayName("TC-COOKIE-02: JwtAuthenticationFilter ưu tiên đọc JWT từ Cookie, fallback Authorization: Bearer")
    void testJwtFilterCookieFirstAndBearerFallback() throws Exception {
        String cookieToken = jwtUtil.generateToken(java.util.Map.of("roles", "ADMIN"), "admin");
        String bearerToken = jwtUtil.generateToken(java.util.Map.of("roles", "EMPLOYEE"), "shipper01");

        User admin = User.builder().id(UUID.randomUUID()).username("admin").password("hash").role(Role.ADMIN).status(UserStatus.ACTIVE).build();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").password("hash").role(Role.EMPLOYEE).status(UserStatus.ACTIVE).build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));

        // 1. Có cả Cookie và Bearer -> ưu tiên Cookie (admin)
        MockHttpServletRequest reqBoth = new MockHttpServletRequest("GET", "/api/v1/auth/me");
        reqBoth.setServletPath("/api/v1/auth/me");
        reqBoth.setCookies(new Cookie("access_token", cookieToken));
        reqBoth.addHeader("Authorization", "Bearer " + bearerToken);
        jwtFilter.doFilterInternal(reqBoth, new MockHttpServletResponse(), filterChain);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("admin", SecurityContextHolder.getContext().getAuthentication().getName());

        // 2. Chỉ có Bearer (Postman) -> fallback Bearer (shipper01)
        SecurityContextHolder.clearContext();
        MockHttpServletRequest reqBearerOnly = new MockHttpServletRequest("GET", "/api/v1/inventories");
        reqBearerOnly.setServletPath("/api/v1/inventories");
        reqBearerOnly.addHeader("Authorization", "Bearer " + bearerToken);
        jwtFilter.doFilterInternal(reqBearerOnly, new MockHttpServletResponse(), filterChain);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("shipper01", SecurityContextHolder.getContext().getAuthentication().getName());
    }

    @Test
    @DisplayName("TC-COOKIE-03: /login, /register-customer, /public/customers/register set cookie; /logout và /change-password xóa cookie")
    void testAuthAndPublicEndpointsSetAndClearCookie() {
        UUID adminId = UUID.randomUUID();
        User admin = User.builder().id(adminId).username("admin").name("Admin").password("encoded").role(Role.ADMIN).status(UserStatus.ACTIVE).build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("123456", "encoded")).thenReturn(true);
        when(authorizationService.getRoleCodes(adminId)).thenReturn(java.util.Set.of("WAREHOUSE_MANAGER"));
        when(authorizationService.getRoleDisplayMap(adminId)).thenReturn(java.util.Map.of("WAREHOUSE_MANAGER", "Quản lý kho"));

        LoginRequest loginReq = new LoginRequest();
        loginReq.setUsername("admin");
        loginReq.setPassword("123456");
        ResponseEntity<ApiResponse<LoginResponse>> loginRes = authController.login(loginReq);
        assertEquals(HttpStatus.OK, loginRes.getStatusCode());
        assertEquals(java.util.List.of("Quản lý kho"), loginRes.getBody().getData().getRoleDisplayNames());
        String loginSetCookie = loginRes.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertNotNull(loginSetCookie);
        assertTrue(loginSetCookie.contains("access_token="));
        assertTrue(loginSetCookie.contains("HttpOnly"));

        CustomerRegisterResponse regPayload = CustomerRegisterResponse.builder()
                .token("cust-jwt")
                .expiresIn(86400000L)
                .user(UserResponse.builder().username("cust01").name("Khách").role(Role.CUSTOMER).build())
                .build();
        when(customerRegistrationService.registerCustomer(any())).thenReturn(regPayload);

        ResponseEntity<ApiResponse<CustomerRegisterResponse>> reg1 = authController.registerCustomer(new CustomerRegisterRequest());
        assertTrue(reg1.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("access_token=cust-jwt"));

        ResponseEntity<ApiResponse<CustomerRegisterResponse>> reg2 = publicCatalogController.registerCustomer(new CustomerRegisterRequest());
        assertTrue(reg2.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("access_token=cust-jwt"));

        ResponseEntity<ApiResponse<Void>> logoutRes = authController.logout();
        assertEquals(HttpStatus.OK, logoutRes.getStatusCode());
        assertTrue(logoutRes.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("Max-Age=0"));

        when(passwordEncoder.matches("oldPass", "encoded")).thenReturn(true);
        when(passwordEncoder.matches("newPass1", "encoded")).thenReturn(false);
        when(passwordEncoder.encode("newPass1")).thenReturn("newEncoded");
        ChangePasswordRequest pwdReq = new ChangePasswordRequest();
        pwdReq.setCurrentPassword("oldPass");
        pwdReq.setNewPassword("newPass1");
        ResponseEntity<ApiResponse<Void>> pwdRes = authController.changePassword(
                pwdReq, new UsernamePasswordAuthenticationToken("admin", "N/A", Collections.emptyList()));
        assertEquals(HttpStatus.OK, pwdRes.getStatusCode());
        assertTrue(pwdRes.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("Max-Age=0"));
    }

    @Test
    @DisplayName("TC-COOKIE-04: SecurityConfig CORS chỉ cho phép whitelist origin, không dùng *")
    void testCorsWhitelistRejectsUnknownOrigin() {
        SecurityConfig config = new SecurityConfig(jwtFilter);
        ReflectionTestUtils.setField(config, "allowedOriginsRaw", "http://localhost:5173, http://localhost:8080");
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/auth/me");
        CorsConfiguration cors = config.corsConfigurationSource().getCorsConfiguration(req);
        assertNotNull(cors);
        assertTrue(Boolean.TRUE.equals(cors.getAllowCredentials()));
        assertFalse(cors.getAllowedOrigins().contains("*"));
        assertEquals("http://localhost:5173", cors.checkOrigin("http://localhost:5173"));
        assertNull(cors.checkOrigin("https://evil.example.com"));
    }

    @Test
    @DisplayName("TC-COOKIE-05: /login trả đúng lý do tạm khóa khi đúng mật khẩu, không lộ lý do khi sai mật khẩu")
    void testLoginInactiveAccountReturnsLockReasonOnlyWithValidPassword() {
        User lockedWithReason = User.builder()
                .id(UUID.randomUUID())
                .username("shipper02")
                .password("encoded")
                .role(Role.EMPLOYEE)
                .status(UserStatus.INACTIVE)
                .lockReason("Nghỉ việc từ 23/12/2026")
                .build();
        when(userRepository.findByUsername("shipper02")).thenReturn(Optional.of(lockedWithReason));
        when(passwordEncoder.matches("wrongpw", "encoded")).thenReturn(false);
        when(passwordEncoder.matches("123456", "encoded")).thenReturn(true);

        LoginRequest wrongPw = new LoginRequest();
        wrongPw.setUsername("shipper02");
        wrongPw.setPassword("wrongpw");
        ResponseEntity<ApiResponse<LoginResponse>> wrongRes = authController.login(wrongPw);
        assertEquals(HttpStatus.UNAUTHORIZED, wrongRes.getStatusCode());
        assertEquals("Tên đăng nhập hoặc mật khẩu không chính xác. Còn 4 lần thử.", wrongRes.getBody().getMessage());
        assertFalse(wrongRes.getBody().getMessage().contains("Nghỉ việc"));

        LoginRequest rightPw = new LoginRequest();
        rightPw.setUsername("shipper02");
        rightPw.setPassword("123456");
        ResponseEntity<ApiResponse<LoginResponse>> lockedRes = authController.login(rightPw);
        assertEquals(HttpStatus.FORBIDDEN, lockedRes.getStatusCode());
        assertEquals("Tài khoản đã bị tạm khóa. Lý do: Nghỉ việc từ 23/12/2026", lockedRes.getBody().getMessage());

        lockedWithReason.setLockReason("   ");
        ResponseEntity<ApiResponse<LoginResponse>> lockedNoReasonRes = authController.login(rightPw);
        assertEquals(HttpStatus.FORBIDDEN, lockedNoReasonRes.getStatusCode());
        assertEquals("Tài khoản đã bị tạm khóa. Vui lòng liên hệ quản trị viên.", lockedNoReasonRes.getBody().getMessage());
    }

    @Test
    @DisplayName("TC-COOKIE-06: Sai mật khẩu 5 lần tạm khóa 15 phút (giữ status ACTIVE), hết hạn tự đăng nhập lại được và reset bộ đếm")
    void testBruteForceProtectionLocksTemporarilyAndResetsOnSuccess() {
        User admin = User.builder()
                .id(UUID.randomUUID())
                .username("admin")
                .name("Quản trị viên")
                .password("encoded")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .failedLoginAttempts(0)
                .build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("wrongpw", "encoded")).thenReturn(false);
        when(passwordEncoder.matches("123456", "encoded")).thenReturn(true);

        LoginRequest wrongReq = new LoginRequest();
        wrongReq.setUsername("admin");
        wrongReq.setPassword("wrongpw");

        // Sai lần 1..4 -> 401 kèm số lần còn lại (4 -> 1)
        for (int attempt = 1; attempt <= 4; attempt++) {
            ResponseEntity<ApiResponse<LoginResponse>> res = authController.login(wrongReq);
            assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
            assertEquals(
                    "Tên đăng nhập hoặc mật khẩu không chính xác. Còn " + (5 - attempt) + " lần thử.",
                    res.getBody().getMessage());
            assertEquals(attempt, admin.getFailedLoginAttempts());
            assertNull(admin.getLockedUntil());
        }

        // Sai lần 5 -> 423 Locked 15 phút, KHÔNG đổi status sang INACTIVE
        ResponseEntity<ApiResponse<LoginResponse>> fifthRes = authController.login(wrongReq);
        assertEquals(HttpStatus.LOCKED, fifthRes.getStatusCode());
        assertTrue(fifthRes.getBody().getMessage().contains("15 phút"));
        assertEquals(UserStatus.ACTIVE, admin.getStatus());
        assertEquals(0, admin.getFailedLoginAttempts());
        assertNotNull(admin.getLockedUntil());
        assertTrue(admin.getLockedUntil().isAfter(LocalDateTime.now().plusMinutes(14)));

        // Trong thời gian đang khóa, dù nhập đúng mật khẩu vẫn bị chặn 423
        LoginRequest rightReq = new LoginRequest();
        rightReq.setUsername("admin");
        rightReq.setPassword("123456");
        ResponseEntity<ApiResponse<LoginResponse>> blockedRightRes = authController.login(rightReq);
        assertEquals(HttpStatus.LOCKED, blockedRightRes.getStatusCode());
        assertTrue(blockedRightRes.getBody().getMessage().contains("thử lại sau"));

        // Hết 15 phút (lockedUntil ở quá khứ) + nhập đúng mật khẩu -> đăng nhập thành công & reset bộ đếm
        admin.setLockedUntil(LocalDateTime.now().minusMinutes(1));
        admin.setFailedLoginAttempts(2);
        ResponseEntity<ApiResponse<LoginResponse>> unlockedRes = authController.login(rightReq);
        assertEquals(HttpStatus.OK, unlockedRes.getStatusCode());
        assertEquals(0, admin.getFailedLoginAttempts());
        assertNull(admin.getLockedUntil());
    }
}
