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
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.UserService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthorizationService authorizationService;
    private final UserService userService;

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
        String normalizedRoleParam = normalizeRoleCodeParam(role);
        Role parsedLegacyRole = parseLegacyRoleOrNull(normalizedRoleParam);
        boolean callerIsAdmin = isAdmin(authentication);
        log.info("API GET users: role={}, status={}, keyword={}, includeCustomers={}", normalizedRoleParam, status, keyword, includeCustomers);
        List<User> users = userRepository.findAll();

        // Mặc định màn Nhân sự chỉ hiển thị tài khoản nội bộ
        // CUSTOMER được quản lý riêng ở CustomersView
        if (normalizedRoleParam != null) {
            users = users.stream()
                    .filter(u -> matchesRoleFilter(u, normalizedRoleParam, parsedLegacyRole))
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
                .map(u -> toUserResponse(u, callerIsAdmin))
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
                .map(u -> ResponseEntity.ok(ApiResponse.ok(toUserResponse(u, callerIsAdmin))))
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
        String normalizedUsername = request.getUsername().trim();
        if (normalizedUsername.length() < 4 || normalizedUsername.chars().anyMatch(Character::isWhitespace)) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "Tên đăng nhập phải có ít nhất 4 ký tự và không chứa khoảng trắng"));
        }

        if (request.getRole() == Role.CUSTOMER) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "Không thể tạo tài khoản khách hàng tại màn Quản lý nhân sự"));
        }

        // BR-024: chỉ OWNER mới được cấp vai trò OWNER, và chỉ tồn tại duy nhất 1 OWNER
        if (request.getRole() == Role.OWNER && !isOwner(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(
                    "Chỉ chủ cửa hàng (OWNER) mới được cấp vai trò OWNER"));
        }
        if (request.getRole() == Role.OWNER && existsAnyActiveOwner(null)) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "Hệ thống chỉ cho phép duy nhất 1 tài khoản Chủ cửa hàng (OWNER)."));
        }

        if (userRepository.existsByUsername(normalizedUsername)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Tên đăng nhập đã tồn tại trong hệ thống"));
        }

        if (request.getBaseSalary() != null && request.getBaseSalary() < 0) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Lương cơ bản không được âm"));
        }

        String normalizedPhone = normalizeOptionalPhone(request.getPhone());
        if (normalizedPhone != null && !normalizedPhone.matches("^0[35789]\\d{8}$")) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "Số điện thoại không hợp lệ (10 chữ số, đầu 03/05/07/08/09)."));
        }

        String rawPassword = (request.getPassword() != null && !request.getPassword().trim().isEmpty())
                ? request.getPassword()
                : "123456";
        if (rawPassword.length() < 6) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mật khẩu phải có ít nhất 6 ký tự"));
        }

        String resolvedName = (request.getName() != null && !request.getName().trim().isEmpty())
                ? request.getName().trim()
                : normalizedUsername;
        LocalDate resolvedStartDate = request.getStartDate() != null
                ? request.getStartDate()
                : LocalDate.now(VIETNAM_ZONE);

        User user = User.builder()
                .name(resolvedName)
                .username(normalizedUsername)
                .password(passwordEncoder.encode(rawPassword))
                .role(request.getRole() != null ? request.getRole() : Role.EMPLOYEE) // Default to EMPLOYEE
                .phone(normalizedPhone)
                .startDate(resolvedStartDate)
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
            // BR-024: ADMIN không được cấp/thu/sửa tài khoản OWNER (kiểm tra cả legacy lẫn RBAC)
            boolean targetIsOwner = isOwnerAccount(user);
            if ((request.getRole() == Role.OWNER || targetIsOwner)
                    && !isOwner(authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.<UserResponse>error(
                                "Chỉ chủ cửa hàng (OWNER) mới được thay đổi tài khoản OWNER"));
            }
            if (request.getRole() == Role.OWNER && existsAnyActiveOwner(user.getId())) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error(
                                "Hệ thống chỉ cho phép duy nhất 1 tài khoản Chủ cửa hàng (OWNER)."));
            }
            String currentUsername = authentication != null ? authentication.getName() : null;
            boolean isSelf = currentUsername != null && currentUsername.equalsIgnoreCase(user.getUsername());
            if (isSelf && request.getRole() != null && request.getRole() != user.getRole()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể tự hạ quyền tài khoản đang đăng nhập"));
            }
            if (request.getRole() != null && request.getRole() != Role.OWNER
                    && targetIsOwner && isLastActiveOwner(user)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể hạ quyền tài khoản Chủ cửa hàng (OWNER) cuối cùng"));
            }
            if (isSelf && request.getStatus() == UserStatus.INACTIVE) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể tự khóa tài khoản đang đăng nhập"));
            }
            // Bảo vệ tài khoản OWNER (kể cả legacy vai_tro lẫn RBAC role OWNER)
            if (request.getStatus() == UserStatus.INACTIVE && targetIsOwner) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể khóa tài khoản Chủ cửa hàng (OWNER)"));
            }

            UserStatus previousStatus = user.getStatus();

            if (request.getBaseSalary() != null && request.getBaseSalary() < 0) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Lương cơ bản không được âm"));
            }
            if (request.getPhone() != null) {
                String normalizedPhone = normalizeOptionalPhone(request.getPhone());
                if (normalizedPhone != null && !normalizedPhone.matches("^0[35789]\\d{8}$")) {
                    return ResponseEntity.badRequest()
                            .body(ApiResponse.<UserResponse>error(
                                    "Số điện thoại không hợp lệ (10 chữ số, đầu 03/05/07/08/09)."));
                }
                user.setPhone(normalizedPhone);
            }
            if (request.getPassword() != null && !request.getPassword().trim().isEmpty()
                    && request.getPassword().length() < 6) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Mật khẩu mới phải có ít nhất 6 ký tự"));
            }

            if (request.getName() != null && !request.getName().trim().isEmpty()) {
                user.setName(request.getName().trim());
            }
            if (request.getRole() != null) user.setRole(request.getRole());
            if (request.getStartDate() != null) user.setStartDate(request.getStartDate());
            if (request.getStatus() != null) {
                user.setStatus(request.getStatus());
                if (request.getStatus() == UserStatus.ACTIVE) {
                    user.setLockReason(null);
                    user.setFailedLoginAttempts(0);
                    user.setLockedUntil(null);
                } else if (request.getStatus() == UserStatus.INACTIVE) {
                    user.setLockReason(normalizeLockReason(request.getLockReason()));
                }
            }
            if (request.getBaseSalary() != null) user.setBaseSalary(request.getBaseSalary());
            if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());

            if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
                user.setPassword(passwordEncoder.encode(request.getPassword()));
                // Admin đổi mật khẩu hộ → vô hiệu hoá mọi phiên đăng nhập cũ của tài khoản này
                user.setPasswordChangedAt(LocalDateTime.now());
            }

            User updated = userRepository.save(user);
            if (updated.getStatus() == UserStatus.INACTIVE && previousStatus != UserStatus.INACTIVE) {
                revokeUserSessionsSafely(updated.getId());
            }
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
            // BR-024: ADMIN không thao tác tài khoản OWNER; không khóa tài khoản OWNER
            boolean targetIsOwner = isOwnerAccount(user);
            if (targetIsOwner && !isOwner(authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.<UserResponse>error(
                                "Chỉ chủ cửa hàng (OWNER) mới được thay đổi tài khoản OWNER"));
            }
            UserStatus nextStatus = user.getStatus() == UserStatus.ACTIVE ? UserStatus.INACTIVE : UserStatus.ACTIVE;
            if (nextStatus == UserStatus.INACTIVE && targetIsOwner) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<UserResponse>error("Không thể khóa tài khoản Chủ cửa hàng (OWNER)"));
            }
            user.setStatus(nextStatus);
            if (nextStatus == UserStatus.ACTIVE) {
                user.setLockReason(null);
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(null);
            }
            User updated = userRepository.save(user);
            if (updated.getStatus() == UserStatus.INACTIVE) {
                revokeUserSessionsSafely(updated.getId());
            }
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
            // BR-024: ADMIN không xóa OWNER (kể cả chỉ có OWNER ở RBAC); không xóa OWNER cuối cùng
            boolean targetIsOwner = isOwnerAccount(user);
            if (targetIsOwner && !isOwner(authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.<Void>error(
                                "Chỉ chủ cửa hàng (OWNER) mới được xóa tài khoản OWNER"));
            }
            if (targetIsOwner && isLastActiveOwner(user)) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<Void>error("Không thể xóa OWNER cuối cùng của hệ thống"));
            }
            userRepository.delete(user);
            log.info("Đã xóa nhân viên ID: {}", id);
            return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa nhân viên thành công"));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.<Void>error("Không tìm thấy nhân viên với ID: " + id)));
    }

    private UserResponse toUserResponse(User user, boolean callerIsAdmin) {
        UserResponse dto = UserResponse.fromEntity(user);
        if (!callerIsAdmin) {
            dto.setBaseSalary(null);
        }
        if (authorizationService != null && user.getId() != null) {
            Set<String> roleCodes = authorizationService.getRoleCodes(user.getId());
            if (roleCodes != null && !roleCodes.isEmpty()) {
                List<String> sorted = roleCodes.stream()
                        .sorted(Comparator.comparingInt((String c) -> "OWNER".equals(c) ? 0 : ("ADMIN".equals(c) ? 1 : 2))
                                .thenComparing(Comparator.naturalOrder()))
                        .collect(Collectors.toList());
                dto.setRoleNames(sorted);
            }
        }
        return dto;
    }

    private String normalizeRoleCodeParam(String role) {
        if (role == null || role.trim().isEmpty()) {
            return null;
        }
        String normalized = role.trim().toUpperCase();
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }
        if ("EMPLOYMENT".equals(normalized)) {
            normalized = "EMPLOYEE";
        }
        return normalized;
    }

    private Role parseLegacyRoleOrNull(String normalizedRole) {
        if (normalizedRole == null) {
            return null;
        }
        try {
            return Role.valueOf(normalizedRole);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean matchesRoleFilter(User user, String normalizedRole, Role legacyRole) {
        if (authorizationService != null && user.getId() != null) {
            Set<String> roleCodes = authorizationService.getRoleCodes(user.getId());
            if (roleCodes != null && !roleCodes.isEmpty()) {
                if (roleCodes.contains(normalizedRole)) {
                    return true;
                }
                // Tương thích bộ lọc legacy EMPLOYEE
                if (legacyRole == Role.EMPLOYEE) {
                    return user.getRole() == Role.EMPLOYEE;
                }
                return false;
            }
        }
        return legacyRole != null && user.getRole() == legacyRole;
    }

    private void revokeUserSessionsSafely(UUID userId) {
        if (userService != null && userId != null) {
            userService.revokeSessions(userId);
        }
    }

    private boolean isOwnerAccount(User target) {
        if (target == null) {
            return false;
        }
        if (target.getRole() == Role.OWNER) {
            return true;
        }
        if (authorizationService != null && target.getId() != null) {
            Set<String> codes = authorizationService.getRoleCodes(target.getId());
            if (codes != null && codes.contains("OWNER")) {
                return true;
            }
        }
        if (userRoleRepository != null && target.getId() != null) {
            return userRoleRepository.findActiveByUserId(target.getId(), LocalDateTime.now()).stream()
                    .anyMatch(ur -> ur.getRole() != null && "OWNER".equals(ur.getRole().getCode()));
        }
        return false;
    }

    private Set<UUID> findAllActiveOwnerIds() {
        Set<UUID> ownerIds = new HashSet<>();
        if (userRoleRepository != null) {
            List<UUID> rbacOwners = userRoleRepository.findActiveUserIdsByRoleCode("OWNER", LocalDateTime.now());
            if (rbacOwners != null) {
                ownerIds.addAll(rbacOwners);
            }
        }
        List<User> legacyOwners = userRepository.findByRole(Role.OWNER);
        if (legacyOwners != null) {
            for (User u : legacyOwners) {
                if (u.getStatus() == UserStatus.ACTIVE && u.getId() != null) {
                    ownerIds.add(u.getId());
                }
            }
        }
        return ownerIds;
    }

    private boolean existsAnyActiveOwner(UUID excludeUserId) {
        return findAllActiveOwnerIds().stream()
                .anyMatch(id -> !id.equals(excludeUserId));
    }

    private String normalizeOptionalPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String trimmed = phone.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeLockReason(String reason) {
        if (reason == null) {
            return null;
        }
        String trimmed = reason.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > 500 ? trimmed.substring(0, 500) : trimmed;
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
     */
    private boolean isLastActiveOwner(User target) {
        if (target == null || !isOwnerAccount(target)) {
            return false;
        }
        Set<UUID> activeOwnerIds = findAllActiveOwnerIds();
        if (activeOwnerIds.isEmpty()) {
            return target.getStatus() == UserStatus.ACTIVE;
        }
        return target.getStatus() == UserStatus.ACTIVE
                && activeOwnerIds.stream().noneMatch(id -> !id.equals(target.getId()));
    }
}

