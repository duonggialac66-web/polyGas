package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.ChangePasswordRequest;
import poly.duantn.dto.CustomerRegisterRequest;
import poly.duantn.dto.CustomerRegisterResponse;
import poly.duantn.dto.LoginRequest;
import poly.duantn.dto.LoginResponse;
import poly.duantn.dto.ProfileUpdateRequest;
import poly.duantn.dto.RegisterRequest;
import poly.duantn.dto.UserResponse;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.AuthCookieService;
import poly.duantn.security.JwtUtil;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.CustomerRegistrationService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * REST Controller xác thực người dùng (Đăng nhập / Đăng ký)
 * Dùng JJWT 0.12.x để tạo JWT thật với HS256, hết hạn sau 24h.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

        private static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
        private static final long LOGIN_LOCK_MINUTES = 15L;

        private final UserRepository userRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtUtil jwtUtil;
        private final CustomerRegistrationService customerRegistrationService;
        private final AuthCookieService authCookieService;
        private final AuthorizationService authorizationService;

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
                LocalDateTime now = LocalDateTime.now();

                // Chống dò mật khẩu: nếu đang trong thời gian tạm khóa 15 phút → chặn ngay (không đổi status sang INACTIVE)
                if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
                        long secondsLeft = Math.max(1L, Duration.between(now, user.getLockedUntil()).getSeconds());
                        long minutesLeft = (secondsLeft + 59L) / 60L;
                        return ResponseEntity.status(HttpStatus.LOCKED)
                                        .body(ApiResponse.error(
                                                        "Tài khoản tạm khóa do nhập sai mật khẩu quá "
                                                                        + MAX_FAILED_LOGIN_ATTEMPTS
                                                                        + " lần. Vui lòng thử lại sau "
                                                                        + minutesLeft + " phút."));
                }

                // Kiểm tra mật khẩu
                if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                        if (user.getLockedUntil() != null && !user.getLockedUntil().isAfter(now)) {
                                user.setLockedUntil(null);
                        }
                        int currentAttempts = user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts();
                        int nextAttempts = currentAttempts + 1;

                        if (nextAttempts >= MAX_FAILED_LOGIN_ATTEMPTS) {
                                user.setFailedLoginAttempts(0);
                                user.setLockedUntil(now.plusMinutes(LOGIN_LOCK_MINUTES));
                                userRepository.save(user);
                                log.warn("Tạm khóa đăng nhập {} phút do nhập sai mật khẩu {} lần: {}",
                                                LOGIN_LOCK_MINUTES, MAX_FAILED_LOGIN_ATTEMPTS, user.getUsername());
                                return ResponseEntity.status(HttpStatus.LOCKED)
                                                .body(ApiResponse.error(
                                                                "Tài khoản tạm khóa do nhập sai mật khẩu quá "
                                                                                + MAX_FAILED_LOGIN_ATTEMPTS
                                                                                + " lần. Vui lòng thử lại sau "
                                                                                + LOGIN_LOCK_MINUTES + " phút."));
                        }

                        user.setFailedLoginAttempts(nextAttempts);
                        userRepository.save(user);
                        int remainingAttempts = MAX_FAILED_LOGIN_ATTEMPTS - nextAttempts;
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error(
                                                        "Tên đăng nhập hoặc mật khẩu không chính xác. Còn "
                                                                        + remainingAttempts + " lần thử."));
                }

                // Kiểm tra trạng thái khóa thủ công bởi Admin
                if (user.getStatus() == UserStatus.INACTIVE) {
                        String reason = user.getLockReason() != null ? user.getLockReason().trim() : "";
                        String message = reason.isEmpty()
                                        ? "Tài khoản đã bị tạm khóa. Vui lòng liên hệ quản trị viên."
                                        : "Tài khoản đã bị tạm khóa. Lý do: " + reason;
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                        .body(ApiResponse.error(message));
                }

                // Đăng nhập đúng -> reset bộ đếm sai mật khẩu và thời gian tạm khóa
                if ((user.getFailedLoginAttempts() != null && user.getFailedLoginAttempts() > 0)
                                || user.getLockedUntil() != null) {
                        user.setFailedLoginAttempts(0);
                        user.setLockedUntil(null);
                        userRepository.save(user);
                }

                // Tạo JWT thật — claims chứa username (subject), roles, userId, name
                Map<String, Object> claims = new HashMap<>();
                claims.put("roles", user.getRole().name());
                claims.put("userId", user.getId().toString());
                claims.put("name", user.getName());
                claims.put("tokenVersion", user.getTokenVersion() == null ? 0 : user.getTokenVersion());

                String token = jwtUtil.generateToken(claims, user.getUsername());
                Set<String> roleCodes = authorizationService.getRoleCodes(user.getId());
                List<String> roleNames = roleCodes != null && !roleCodes.isEmpty()
                                ? new ArrayList<>(roleCodes)
                                : List.of();
                List<String> roleDisplayNames = resolveRoleDisplayNames(user.getId(), roleNames);

                LoginResponse response = LoginResponse.builder()
                                .token(token)
                                .username(user.getUsername())
                                .name(user.getName())
                                .role(user.getRole().name())
                                .roleNames(roleNames)
                                .roleDisplayNames(roleDisplayNames)
                                .expiresIn(jwtUtil.getExpirationMs())
                                .build();

                log.info("Đăng nhập thành công: {} ({})", user.getUsername(), user.getRole());
                return ResponseEntity.ok()
                                .header(HttpHeaders.SET_COOKIE, authCookieService.buildLoginCookie(token).toString())
                                .body(ApiResponse.ok(response, "Đăng nhập thành công"));
        }

        /**
         * Đăng ký tài khoản nội bộ mới (CHỈ ADMIN)
         * POST /api/v1/auth/register
         * Lưu ý bảo mật: endpoint nằm trong vùng permitAll nên phải tự kiểm tra quyền ADMIN
         * để tránh việc người dùng ẩn danh tự tạo tài khoản quản trị.
         */
        @PostMapping("/register")
        public ResponseEntity<ApiResponse<UserResponse>> register(
                        @RequestBody RegisterRequest request,
                        Authentication authentication) {
                if (!isAdmin(authentication)) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                        .body(ApiResponse.error(
                                                        "Chỉ quản trị viên mới được tạo tài khoản nội bộ. Vui lòng liên hệ quản trị viên"));
                }
                if (request.getRole() == Role.CUSTOMER) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error(
                                                        "Tài khoản khách hàng vui lòng đăng ký tại /api/v1/auth/register-customer"));
                }
                if (request.getUsername() == null || request.getUsername().isBlank()) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Tên đăng nhập không được để trống"));
                }
                if (request.getPassword() == null || request.getPassword().length() < 6) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Mật khẩu phải có ít nhất 6 ký tự"));
                }
                if (userRepository.existsByUsername(request.getUsername().trim())) {
                        return ResponseEntity.status(HttpStatus.CONFLICT)
                                        .body(ApiResponse.error(
                                                        "Tên đăng nhập '" + request.getUsername() + "' đã tồn tại"));
                }

                User user = User.builder()
                                .name(request.getName() != null ? request.getName() : request.getUsername())
                                .username(request.getUsername().trim())
                                .password(passwordEncoder.encode(request.getPassword()))
                                .role(request.getRole() != null ? request.getRole() : Role.EMPLOYEE)
                                .phone(request.getPhone())
                                .status(UserStatus.ACTIVE)
                                .baseSalary(0.0)
                                .build();

                User saved = userRepository.save(user);
                log.info("Admin {} đã tạo tài khoản nội bộ: {} ({})",
                                authentication.getName(), saved.getUsername(), saved.getRole());
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ApiResponse.ok(UserResponse.fromEntity(saved), "Đăng ký tài khoản thành công"));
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
                                .header(HttpHeaders.SET_COOKIE,
                                                authCookieService.buildLoginCookie(response.getToken()).toString())
                                .body(ApiResponse.ok(response, "Đăng ký tài khoản khách hàng thành công"));
        }

        /**
         * Đăng xuất — xóa cookie HttpOnly chứa JWT trên trình duyệt
         * POST /api/v1/auth/logout
         */
        @PostMapping("/logout")
        public ResponseEntity<ApiResponse<Void>> logout() {
                return ResponseEntity.ok()
                                .header(HttpHeaders.SET_COOKIE, authCookieService.buildLogoutCookie().toString())
                                .body(ApiResponse.<Void>ok(null, "Đăng xuất thành công"));
        }

        /**
         * Lấy thông tin người dùng hiện tại (JWT đã được JwtAuthenticationFilter xác thực)
         * GET /api/v1/auth/me
         * Header: Authorization: Bearer <token>
         */
        @GetMapping("/me")
        public ResponseEntity<ApiResponse<UserResponse>> getMe(Authentication authentication) {
                User user = currentUser(authentication);
                if (user == null) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Phiên đăng nhập không hợp lệ hoặc đã hết hạn"));
                }
                UserResponse dto = UserResponse.fromEntity(user);
                Set<String> roleCodes = authorizationService.getRoleCodes(user.getId());
                if (roleCodes != null && !roleCodes.isEmpty()) {
                        List<String> roleNames = new ArrayList<>(roleCodes);
                        dto.setRoleNames(roleNames);
                        dto.setRoleDisplayNames(resolveRoleDisplayNames(user.getId(), roleNames));
                }
                return ResponseEntity.ok(ApiResponse.ok(dto, "OK"));
        }

        /**
         * Cập nhật hồ sơ cá nhân — chỉ các field an toàn (họ tên, số điện thoại, ảnh đại diện)
         * PUT /api/v1/auth/me
         */
        @PutMapping("/me")
        public ResponseEntity<ApiResponse<UserResponse>> updateMe(
                        @RequestBody ProfileUpdateRequest request,
                        Authentication authentication) {
                User user = currentUser(authentication);
                if (user == null) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Phiên đăng nhập không hợp lệ hoặc đã hết hạn"));
                }

                if (request.getName() != null) {
                        String name = request.getName().trim();
                        if (name.isEmpty()) {
                                return ResponseEntity.badRequest()
                                                .body(ApiResponse.error("Họ tên không được để trống"));
                        }
                        if (name.length() > 255) {
                                return ResponseEntity.badRequest()
                                                .body(ApiResponse.error("Họ tên tối đa 255 ký tự"));
                        }
                        user.setName(name);
                }

                if (request.getPhone() != null) {
                        String phone = request.getPhone().trim();
                        if (phone.length() > 20) {
                                return ResponseEntity.badRequest()
                                                .body(ApiResponse.error("Số điện thoại tối đa 20 ký tự"));
                        }
                        user.setPhone(phone.isEmpty() ? null : phone);
                }

                if (request.getAvatarUrl() != null) {
                        String avatarUrl = request.getAvatarUrl().trim();
                        if (avatarUrl.length() > 500) {
                                return ResponseEntity.badRequest()
                                                .body(ApiResponse.error("Đường dẫn ảnh đại diện quá dài"));
                        }
                        user.setAvatarUrl(avatarUrl.isEmpty() ? null : avatarUrl);
                }

                User saved = userRepository.save(user);
                log.info("Người dùng {} đã cập nhật hồ sơ cá nhân", saved.getUsername());
                return ResponseEntity.ok(
                                ApiResponse.ok(UserResponse.fromEntity(saved), "Cập nhật hồ sơ thành công"));
        }

        /**
         * Đổi mật khẩu tự phục vụ (bắt buộc xác nhận mật khẩu hiện tại).
         * Mọi JWT phát hành trước thời điểm này sẽ bị từ chối ở request kế tiếp.
         * POST /api/v1/auth/change-password
         */
        @PostMapping("/change-password")
        public ResponseEntity<ApiResponse<Void>> changePassword(
                        @RequestBody ChangePasswordRequest request,
                        Authentication authentication) {
                User user = currentUser(authentication);
                if (user == null) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Phiên đăng nhập không hợp lệ hoặc đã hết hạn"));
                }

                if (request.getCurrentPassword() == null || request.getCurrentPassword().isBlank()) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Vui lòng nhập mật khẩu hiện tại"));
                }
                if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Mật khẩu hiện tại không chính xác"));
                }
                if (request.getNewPassword() == null || request.getNewPassword().length() < 6) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Mật khẩu mới phải có ít nhất 6 ký tự"));
                }
                if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
                        return ResponseEntity.badRequest()
                                        .body(ApiResponse.error("Mật khẩu mới phải khác mật khẩu hiện tại"));
                }

                user.setPassword(passwordEncoder.encode(request.getNewPassword()));
                user.setPasswordChangedAt(LocalDateTime.now());
                userRepository.save(user);

                log.info("Người dùng {} đã đổi mật khẩu — các token cũ bị vô hiệu hoá", user.getUsername());
                return ResponseEntity.ok()
                                .header(HttpHeaders.SET_COOKIE, authCookieService.buildLogoutCookie().toString())
                                .body(ApiResponse.<Void>ok(null,
                                                "Đổi mật khẩu thành công. Vui lòng đăng nhập lại bằng mật khẩu mới."));
        }

        /**
         * Lấy danh sách permissions của user hiện tại
         * GET /api/v1/auth/me/permissions
         */
        @GetMapping("/me/permissions")
        public ResponseEntity<ApiResponse<java.util.Set<PermissionCode>>> getMyPermissions(
                        Authentication authentication) {
                User user = currentUser(authentication);
                if (user == null) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(ApiResponse.error("Phiên đăng nhập không hợp lệ hoặc đã hết hạn"));
                }

                // Get user's permissions from AuthorizationService
                java.util.Set<PermissionCode> permissions = authorizationService.getPermissions(user.getId());
                
                log.debug("User {} has {} permissions", user.getUsername(), permissions.size());
                return ResponseEntity.ok(ApiResponse.ok(permissions, "OK"));
        }

        /**
         * Lấy User đang đăng nhập từ SecurityContext (JwtAuthenticationFilter gắn sau khi xác thực JWT)
         */
        private List<String> resolveRoleDisplayNames(java.util.UUID userId, List<String> roleCodes) {
                Map<String, String> displayMap = authorizationService.getRoleDisplayMap(userId);
                if (displayMap != null && !displayMap.isEmpty()) {
                        return new ArrayList<>(displayMap.values());
                }
                return List.of();
        }

        private User currentUser(Authentication authentication) {
                if (authentication == null || !authentication.isAuthenticated()) {
                        return null;
                }
                return userRepository.findByUsername(authentication.getName()).orElse(null);
        }

        /**
         * Kiểm tra người gọi có quyền tạo người dùng hay không.
         * Phase 6A: dùng permission thay vì so sánh chuỗi "ADMIN".
         */
        private boolean isAdmin(Authentication authentication) {
                if (authentication == null || !authentication.isAuthenticated()) {
                        return false;
                }
                User user = userRepository.findByUsername(authentication.getName()).orElse(null);
                return user != null && authorizationService.has(user.getId(), PermissionCode.USER_CREATE);
        }

}
