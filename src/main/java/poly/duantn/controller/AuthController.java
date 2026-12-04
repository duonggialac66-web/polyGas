package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CustomerRegisterRequest;
import poly.duantn.dto.CustomerRegisterResponse;
import poly.duantn.dto.LoginRequest;
import poly.duantn.dto.LoginResponse;
import poly.duantn.dto.RegisterRequest;
import poly.duantn.dto.UserResponse;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.JwtUtil;
import poly.duantn.service.CustomerRegistrationService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * REST Controller xác thực người dùng (Đăng nhập / Đăng ký)
 * Dùng JJWT 0.12.x để tạo JWT thật với HS256, hết hạn sau 24h.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

        private final UserRepository userRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtUtil jwtUtil;
        private final CustomerRegistrationService customerRegistrationService;

        /**
         * Đăng nhập
         * POST /api/v1/auth/login
         * Body: { "username": "admin", "password": "123456" }
         * Response: { token, username, name, role, expiresIn }
         */
        @PostMapping("/login")
        public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody LoginRequest request) {
                // Validate input
                if (request.getUsername() == null || request.getUsername().isBlank()) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Tên đăng nhập không được để trống"));
                }
                if (request.getPassword() == null || request.getPassword().isBlank()) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Mật khẩu không được để trống"));
                }

                // Tìm user
                Optional<User> userOpt = userRepository.findByUsername(request.getUsername().trim());
                if (userOpt.isEmpty()) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Tên đăng nhập hoặc mật khẩu không chính xác"));
                }

                User user = userOpt.get();

                // Kiểm tra mật khẩu
                if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Tên đăng nhập hoặc mật khẩu không chính xác"));
                }

                // Kiểm tra trạng thái
                if (user.getStatus() == UserStatus.INACTIVE) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                        .body(ApiResponse.error(
                                                        "Tài khoản đã bị vô hiệu hóa. Vui lòng liên hệ quản trị viên"));
                }

                // Tạo JWT thật — claims chứa username (subject), roles, permissions, userId, name
                List<String> permissions = user.getPermissionList();
                Map<String, Object> claims = new HashMap<>();
                claims.put("roles", user.getRole().name());
                claims.put("permissions", permissions);
                claims.put("userId", user.getId().toString());
                claims.put("name", user.getName());

                String token = jwtUtil.generateToken(claims, user.getUsername());

                LoginResponse response = LoginResponse.builder()
                                .userId(user.getId())
                                .token(token)
                                .username(user.getUsername())
                                .name(user.getName())
                                .role(user.getRole().name())
                                .permissions(permissions)
                                .expiresIn(jwtUtil.getExpirationMs())
                                .build();

                log.info("Đăng nhập thành công: {} ({}, perms={})", user.getUsername(), user.getRole(), permissions);
                return ResponseEntity.ok(ApiResponse.ok(response, "Đăng nhập thành công"));
        }

        /**
         * Đăng ký tài khoản công khai — CHỈ DÀNH CHO KHÁCH HÀNG (Role.CUSTOMER).
         * Nhân viên / Quản lý do Quản trị viên (Admin) tạo trong mục Quản lý nhân sự.
         * POST /api/v1/auth/register
         */
        @PostMapping("/register")
        public ResponseEntity<ApiResponse<CustomerRegisterResponse>> register(@RequestBody RegisterRequest request) {
                if (request.getRole() != null && request.getRole() != Role.CUSTOMER) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                        .body(ApiResponse.error(
                                                        "Chỉ khách hàng mới có thể tự đăng ký tài khoản. Tài khoản nhân viên do Quản trị viên cấp!"));
                }
                if (request.getUsername() == null || request.getUsername().isBlank()) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Tên đăng nhập không được để trống"));
                }
                if (request.getPassword() == null || request.getPassword().length() < 6) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Mật khẩu phải có ít nhất 6 ký tự"));
                }
                if (request.getPhone() == null || !request.getPhone().trim().matches("^0[35789][0-9]{8}$")) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Số điện thoại phải gồm 10 chữ số hợp lệ (VD: 0908123456)"));
                }
                if (request.getAddress() == null || request.getAddress().isBlank()) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Địa chỉ giao gas không được để trống"));
                }
                if (userRepository.existsByUsername(request.getUsername().trim())) {
                        return ResponseEntity.status(HttpStatus.CONFLICT)
                                        .body(ApiResponse.error(
                                                        "Tên đăng nhập '" + request.getUsername() + "' đã tồn tại"));
                }

                CustomerRegisterRequest registerReq = CustomerRegisterRequest.builder()
                                .username(request.getUsername().trim())
                                .password(request.getPassword())
                                .name(request.getName() != null && !request.getName().isBlank()
                                                ? request.getName().trim()
                                                : request.getUsername().trim())
                                .phone(request.getPhone().trim())
                                .address(request.getAddress().trim())
                                .customerTier(request.getCustomerTier())
                                .build();

                CustomerRegisterResponse response = customerRegistrationService.registerCustomer(registerReq);
                log.info("Khách hàng tự đăng ký qua /auth/register: {}", registerReq.getUsername());
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok(response, "Đăng ký tài khoản khách hàng thành công"));
        }

        /**
         * Đăng ký tài khoản Khách hàng mới (tạo đồng thời User role CUSTOMER & hồ sơ Customer)
         * POST /api/v1/auth/register-customer
         */
        @PostMapping("/register-customer")
        public ResponseEntity<ApiResponse<CustomerRegisterResponse>> registerCustomer(
                        @Valid @RequestBody CustomerRegisterRequest request) {
                log.info("API POST /api/v1/auth/register-customer - username={}", request.getUsername());
                CustomerRegisterResponse response = customerRegistrationService.registerCustomer(request);
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok(response, "Đăng ký tài khoản khách hàng thành công"));
        }

        /**
         * Lấy thông tin người dùng hiện tại từ JWT trong Authorization header
         * GET /api/v1/auth/me
         * Header: Authorization: Bearer <token>
         */
        @GetMapping("/me")
        public ResponseEntity<ApiResponse<UserResponse>> getMe(
                        @RequestHeader(value = "Authorization", required = false) String authHeader) {
                if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Không tìm thấy token xác thực"));
                }

                String token = authHeader.substring(7);
                try {
                        if (!jwtUtil.isTokenValid(token)) {
                                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                                .body(ApiResponse.error("Token không hợp lệ hoặc đã hết hạn"));
                        }

                        String username = jwtUtil.extractUsername(token);
                        return userRepository.findByUsername(username)
                                        .map(u -> ResponseEntity.ok(ApiResponse.ok(UserResponse.fromEntity(u), "OK")))
                                        .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                                        .body(ApiResponse.error("Tài khoản không tồn tại")));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Token không hợp lệ: " + e.getMessage()));
                }
        }

}
