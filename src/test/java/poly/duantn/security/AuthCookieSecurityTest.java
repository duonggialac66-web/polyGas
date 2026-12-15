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
        User admin = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").password("encoded").role(Role.ADMIN).status(UserStatus.ACTIVE).build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("123456", "encoded")).thenReturn(true);

        LoginRequest loginReq = new LoginRequest();
        loginReq.setUsername("admin");
        loginReq.setPassword("123456");
        ResponseEntity<ApiResponse<LoginResponse>> loginRes = authController.login(loginReq);
        assertEquals(HttpStatus.OK, loginRes.getStatusCode());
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
}
