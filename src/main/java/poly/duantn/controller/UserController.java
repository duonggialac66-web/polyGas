package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.UserRequest;
import poly.duantn.dto.UserResponse;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.RequirePermission;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST Controller quản lý Nhân viên & Người dùng (Employment / User Management)
 * Cung cấp đầy đủ API RESTful cho Frontend VueJS điều hướng và quản lý.
 */
@RestController
@RequestMapping({"/api/v1/users", "/api/v1/employees"})
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Lấy danh sách nhân viên nội bộ có hỗ trợ tìm kiếm và lọc.
     * Mặc định loại bỏ tài khoản CUSTOMER khỏi màn Quản lý nhân sự trừ khi truyền role=CUSTOMER hoặc includeCustomers=true.
     * GET /api/v1/users hoặc GET /api/v1/employees
     */
    @GetMapping
    @RequirePermission(PermissionCode.USER_VIEW)
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "false") boolean includeCustomers,
            Authentication authentication
    ) {
        Role parsedRole = parseRoleParam(role);
        boolean callerIsAdmin = isAdmin(authentication);
        log.info("API GET users: role={}, status={}, keyword={}, includeCustomers={}", parsedRole, status, keyword, includeCustomers);
        List<User> users = userRepository.findAll();

        // Mặc định màn Nhân sự chỉ hiển thị tài khoản nội bộ (ADMIN, EMPLOYMENT)
        // CUSTOMER được quản lý riêng ở CustomersView
        if (parsedRole != null) {
            users = users.stream()
                    .filter(u -> matchesRole(u.getRole(), parsedRole))
                    .collect(Collectors.toList());
        } else if (!includeCustomers) {
            users = users.stream()
                    .filter(u -> u.getRole() != Role.CUSTOMER)
                    .collect(Collectors.toList());
        }

        // Lọc theo status nếu có
        if (status != null) {
            users = users.stream()
                    .filter(u -> u.getStatus() == status)
                    .collect(Collectors.toList());
        }

        // Lọc theo từ khóa (tên, username, sđt) nếu có
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.toLowerCase().trim();
            users = users.stream()
                    .filter(u -> (u.getName() != null && u.getName().toLowerCase().contains(kw))
                            || (u.getUsername() != null && u.getUsername().toLowerCase().contains(kw))
                            || (u.getPhone() != null && u.getPhone().contains(kw)))
                    .collect(Collectors.toList());
        }

        List<UserResponse> responses = users.stream()
                .map(UserResponse::fromEntity)
                .peek(dto -> {
                    if (!callerIsAdmin) {
                        dto.setBaseSalary(null);
                    }
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(responses, "Lấy danh sách nhân viên thành công"));
    }

    /**
     * Lấy chi tiết một nhân viên theo ID
     * GET /api/v1/users/{id}
     */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.USER_VIEW)
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        boolean callerIsAdmin = isAdmin(authentication);
        return userRepository.findById(id)
                .map(u -> {
                    UserResponse dto = UserResponse.fromEntity(u);
                    if (!callerIsAdmin) {
                        dto.setBaseSalary(null);
                    }
                    return ResponseEntity.ok(ApiResponse.ok(dto));
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("Không tìm thấy nhân viên với ID: " + id)));
    }

    /**
     * Thêm mới nhân viên
     * POST /api/v1/users
     */
    @PostMapping
    @RequirePermission(PermissionCode.USER_CREATE)
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @RequestBody UserRequest request,
            Authentication authentication) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Tên đăng nhập không được để trống"));
        }

        if (request.getRole() == Role.CUSTOMER) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "Không thể tạo tài khoản khách hàng tại màn Quản lý nhân sự"));
        }

        // BR-024: chỉ OWNER mới được cấp vai trò OWNER
        if (request.getRole() == Role.OWNER && !isOwner(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(
                    "Chỉ chủ cửa hàng (OWNER) mới được cấp vai trò OWNER"));
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Tên đăng nhập đã tồn tại trong hệ thống"));
        }

        String rawPassword = (request.getPassword() != null && !request.getPassword().trim().isEmpty())
                ? request.getPassword()
                : "123456";

        User user = User.builder()
                .name(request.getName() != null ? request.getName() : request.getUsername())
                .username(request.getUsername().trim())
                .password(passwordEncoder.encode(rawPassword))
                .role(request.getRole() != null ? request.getRole() : Role.EMPLOYEE) // Default to EMPLOYEE
                .phone(request.getPhone())
                .startDate(request.getStartDate())
                .status(request.getStatus() != null ? request.getStatus() : UserStatus.ACTIVE)
                .baseSalary(request.getBaseSalary() != null ? request.getBaseSalary() : 0.0)
                .avatarUrl(request.getAvatarUrl())
                .build();

        User saved = userRepository.save(user);
        log.info("Đã tạo mới nhân viên: {}", saved.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(UserResponse.fromEntity(saved), "Tạo nhân viên thành công"));
    }

    /**
     * Cập nhật thông tin nhân viên
     * PUT /api/v1/users/{id}
     */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCode.USER_UPDATE)
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable UUID id,
            @RequestBody UserRequest request,
            Authentication authentication
    ) {
        return userRepository.findById(id).map(user -> {
            if (user.getRole() == Role.CUSTOMER) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error(
                                "Tài khoản khách hàng được quản lý riêng, không thể chuyển đổi vai trò tại màn Nhân sự"));
            }
            if (request.getRole() == Role.CUSTOMER) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error(
                                "Không thể gán vai trò CUSTOMER cho tài khoản nhân sự nội bộ"));
            }
            // BR-024: ADMIN không được cấp/thu vai trò OWNER
            if ((request.getRole() == Role.OWNER || user.getRole() == Role.OWNER)
                    && !isOwner(authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.<UserResponse>error(
                                "Chỉ chủ cửa hàng (OWNER) mới được thay đổi tài khoản OWNER"));
            }
            String currentUsername = authentication != null ? authentication.getName() : null;
            boolean isSelf = currentUsername != null && currentUsername.equalsIgnoreCase(user.getUsername());
            if (isSelf && request.getRole() != null && request.getRole() != user.getRole()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể tự hạ quyền tài khoản đang đăng nhập"));
            }
            if (isSelf && request.getStatus() == UserStatus.INACTIVE) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể tự khóa tài khoản đang đăng nhập"));
            }
            // BR-024: không khóa OWNER cuối cùng
            if (request.getStatus() == UserStatus.INACTIVE
                    && user.getRole() == Role.OWNER && isLastActiveOwner(user)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể khóa OWNER cuối cùng của hệ thống"));
            }

            if (request.getName() != null) user.setName(request.getName());
            if (request.getRole() != null) user.setRole(request.getRole());
            if (request.getPhone() != null) user.setPhone(request.getPhone());
            if (request.getStartDate() != null) user.setStartDate(request.getStartDate());
            if (request.getStatus() != null) user.setStatus(request.getStatus());
            if (request.getBaseSalary() != null) user.setBaseSalary(request.getBaseSalary());
            if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());

            if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
                user.setPassword(passwordEncoder.encode(request.getPassword()));
                // Admin đổi mật khẩu hộ → vô hiệu hoá mọi phiên đăng nhập cũ của tài khoản này
                user.setPasswordChangedAt(LocalDateTime.now());
            }

            User updated = userRepository.save(user);
            log.info("Đã cập nhật nhân viên: {}", updated.getUsername());
            return ResponseEntity.ok(ApiResponse.ok(UserResponse.fromEntity(updated), "Cập nhật thành công"));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Không tìm thấy nhân viên với ID: " + id)));
    }

    /**
     * Đổi nhanh trạng thái nhân viên (ACTIVE <-> INACTIVE)
     * PATCH /api/v1/users/{id}/toggle-status
     */
    @PatchMapping("/{id}/toggle-status")
    @RequirePermission(PermissionCode.USER_DISABLE)
    public ResponseEntity<ApiResponse<UserResponse>> toggleStatus(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        return userRepository.findById(id).map(user -> {
            String currentUsername = authentication != null ? authentication.getName() : null;
            if (currentUsername != null && currentUsername.equalsIgnoreCase(user.getUsername())
                    && user.getStatus() == UserStatus.ACTIVE) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể tự khóa chính tài khoản đang đăng nhập"));
            }
            // BR-024: ADMIN không thao tác tài khoản OWNER; không khóa OWNER cuối cùng
            if (user.getRole() == Role.OWNER && !isOwner(authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.<UserResponse>error(
                                "Chỉ chủ cửa hàng (OWNER) mới được thay đổi tài khoản OWNER"));
            }
            if (user.getRole() == Role.OWNER && user.getStatus() == UserStatus.ACTIVE && isLastActiveOwner(user)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể khóa OWNER cuối cùng của hệ thống"));
            }
            user.setStatus(user.getStatus() == UserStatus.ACTIVE ? UserStatus.INACTIVE : UserStatus.ACTIVE);
            User updated = userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.ok(
                    UserResponse.fromEntity(updated),
                    "Đã chuyển trạng thái thành: " + updated.getStatus()
            ));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Không tìm thấy nhân viên với ID: " + id)));
    }

    /**
     * Xóa nhân viên theo ID
     * DELETE /api/v1/users/{id}
     */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCode.USER_DISABLE)
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        return userRepository.findById(id).map(user -> {
            String currentUsername = authentication != null ? authentication.getName() : null;
            if (currentUsername != null && currentUsername.equalsIgnoreCase(user.getUsername())) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<Void>error("Không thể tự xóa chính tài khoản đang đăng nhập"));
            }
            // BR-024: ADMIN không xóa OWNER; không xóa OWNER cuối cùng
            if (user.getRole() == Role.OWNER && !isOwner(authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.<Void>error(
                                "Chỉ chủ cửa hàng (OWNER) mới được xóa tài khoản OWNER"));
            }
            if (user.getRole() == Role.OWNER && isLastActiveOwner(user)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<Void>error("Không thể xóa OWNER cuối cùng của hệ thống"));
            }
            userRepository.delete(user);
            log.info("Đã xóa nhân viên ID: {}", id);
            return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa nhân viên thành công"));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.<Void>error("Không tìm thấy nhân viên với ID: " + id)));
    }

    private Role parseRoleParam(String role) {
        if (role == null || role.trim().isEmpty()) {
            return null;
        }
        String normalized = role.trim().toUpperCase();
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }
        // Accept both EMPLOYMENT and EMPLOYEE (they mean the same)
        if ("EMPLOYMENT".equals(normalized)) {
            normalized = "EMPLOYEE";
        }
        try {
            return Role.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new poly.duantn.exception.BadRequestException("Vai trò không hợp lệ: " + role);
        }
    }

    /**
     * Check if user role matches the target role
     */
    private boolean matchesRole(Role userRole, Role targetRole) {
        return userRole == targetRole;
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())
                        || "ADMIN".equals(a.getAuthority())
                        || "ROLE_OWNER".equals(a.getAuthority()));
    }

    /** Người gọi có vai trò OWNER hay không (dùng cho guard BR-024). */
    private boolean isOwner(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_OWNER".equals(a.getAuthority()) || "OWNER".equals(a.getAuthority()));
    }

    /**
     * Kiểm tra {@code target} có phải OWNER đang hoạt động cuối cùng hay không.
     * Đếm trực tiếp trên bảng người dùng vì dữ liệu legacy chưa chuyển hết sang UserRole.
     */
    private boolean isLastActiveOwner(User target) {
        long activeOwners = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.OWNER && u.getStatus() == UserStatus.ACTIVE)
                .count();
        return target.getStatus() == UserStatus.ACTIVE && activeOwners <= 1;
    }
}

