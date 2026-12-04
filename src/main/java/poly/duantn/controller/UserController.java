package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.AppointManagerRequest;
import poly.duantn.dto.PermissionCatalogItemResponse;
import poly.duantn.dto.UserRequest;
import poly.duantn.dto.UserResponse;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.ManagerPermission;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.UserRepository;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST Controller quản lý Nhân viên & Bổ nhiệm Quản lý (Employment / User Management)
 * - CHỈ ADMIN mới có quyền tạo tài khoản nhân viên, bổ nhiệm Quản lý, phân quyền giới hạn, khóa/mở hoặc xóa.
 * - Quản lý có quyền MANAGE_EMPLOYEES được xem danh sách để theo dõi vận hành.
 */
@RestController
@RequestMapping({"/api/v1/users", "/api/v1/employees"})
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Danh mục quyền giới hạn trong hệ thống để Admin phân cho Quản lý
     * GET /api/v1/users/permissions-catalog
     */
    @GetMapping("/permissions-catalog")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<PermissionCatalogItemResponse>>> getPermissionsCatalog() {
        List<PermissionCatalogItemResponse> catalog = Arrays.stream(ManagerPermission.values())
                .map(p -> PermissionCatalogItemResponse.builder()
                        .code(p.name())
                        .label(p.getLabel())
                        .description(p.getDescription())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok(catalog, "Lấy danh mục quyền giới hạn thành công"));
    }

    /**
     * Lấy danh sách nhân sự có hỗ trợ tìm kiếm và lọc
     * GET /api/v1/users hoặc GET /api/v1/employees
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_MANAGE_EMPLOYEES') or hasAuthority('PERM_MANAGE_ORDERS')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET users: role={}, status={}, keyword={}", role, status, keyword);
        List<User> users = userRepository.findAll();

        if (role != null) {
            users = users.stream()
                    .filter(u -> u.getRole() == role)
                    .collect(Collectors.toList());
        }

        if (status != null) {
            users = users.stream()
                    .filter(u -> u.getStatus() == status)
                    .collect(Collectors.toList());
        }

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
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(responses, "Lấy danh sách nhân sự thành công"));
    }

    /**
     * Lấy chi tiết một nhân viên theo ID
     * GET /api/v1/users/{id}
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_MANAGE_EMPLOYEES')")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân sự", "id", id));
        return ResponseEntity.ok(ApiResponse.ok(UserResponse.fromEntity(user)));
    }

    /**
     * Admin tạo mới tài khoản nhân viên (hoặc tạo đồng thời bổ nhiệm làm Quản lý kèm quyền giới hạn)
     * POST /api/v1/users
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@RequestBody UserRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            throw new BadRequestException("Tên đăng nhập không được để trống");
        }
        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BadRequestException("Tên đăng nhập '" + username + "' đã tồn tại trong hệ thống");
        }

        Role targetRole = request.getRole() != null ? request.getRole() : Role.EMPLOYEE;
        if (targetRole == Role.ADMIN) {
            throw new BadRequestException("Không thể tạo thêm tài khoản ADMIN qua form nhân sự");
        }
        if (targetRole == Role.CUSTOMER) {
            throw new BadRequestException("Tài khoản Khách hàng do khách tự đăng ký tại trang Đăng ký");
        }

        String storedPermissions = resolvePermissionsForRole(targetRole, request.getPermissions());

        String rawPassword = (request.getPassword() != null && !request.getPassword().trim().isEmpty())
                ? request.getPassword()
                : "123456";
        if (rawPassword.length() < 6) {
            throw new BadRequestException("Mật khẩu phải có ít nhất 6 ký tự");
        }

        User user = User.builder()
                .name(request.getName() != null && !request.getName().isBlank() ? request.getName().trim() : username)
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .role(targetRole)
                .permissions(storedPermissions)
                .phone(request.getPhone())
                .startDate(request.getStartDate())
                .status(request.getStatus() != null ? request.getStatus() : UserStatus.ACTIVE)
                .baseSalary(request.getBaseSalary() != null ? request.getBaseSalary() : 0.0)
                .avatarUrl(request.getAvatarUrl())
                .build();

        User saved = userRepository.save(user);
        log.info("Admin đã tạo tài khoản nhân sự: {} (role={}, permissions={})",
                saved.getUsername(), saved.getRole(), saved.getPermissions());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(UserResponse.fromEntity(saved), "Tạo tài khoản nhân viên thành công"));
    }

    /**
     * Admin cập nhật thông tin hồ sơ nhân viên (và quyền quản lý nếu thay đổi)
     * PUT /api/v1/users/{id}
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable UUID id,
            @RequestBody UserRequest request
    ) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân sự", "id", id));

        if (request.getName() != null) user.setName(request.getName().trim());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getStartDate() != null) user.setStartDate(request.getStartDate());
        if (request.getStatus() != null) user.setStatus(request.getStatus());
        if (request.getBaseSalary() != null) user.setBaseSalary(request.getBaseSalary());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());

        if (request.getRole() != null && request.getRole() != user.getRole()) {
            if (user.getRole() == Role.ADMIN || user.getRole() == Role.CUSTOMER) {
                throw new BadRequestException("Chỉ có thể bổ nhiệm/điều chỉnh chức vụ giữa Nhân viên và Quản lý");
            }
            if (request.getRole() != Role.EMPLOYEE && request.getRole() != Role.MANAGER) {
                throw new BadRequestException("Chức vụ nhân sự chỉ cho phép Nhân viên (EMPLOYEE) hoặc Quản lý (MANAGER)");
            }
            user.setRole(request.getRole());
        }

        if (user.getRole() == Role.MANAGER) {
            if (request.getPermissions() != null) {
                user.setPermissions(resolvePermissionsForRole(Role.MANAGER, request.getPermissions()));
            } else if (user.getPermissionList().isEmpty()) {
                throw new BadRequestException("Nhân viên được bổ nhiệm làm Quản lý phải được phân ít nhất 1 quyền hạn");
            }
        } else {
            user.setPermissions(null);
        }

        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            if (request.getPassword().length() < 6) {
                throw new BadRequestException("Mật khẩu mới phải có ít nhất 6 ký tự");
            }
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        User updated = userRepository.save(user);
        log.info("Admin đã cập nhật nhân sự: {} (role={}, perms={})",
                updated.getUsername(), updated.getRole(), updated.getPermissions());
        return ResponseEntity.ok(ApiResponse.ok(UserResponse.fromEntity(updated), "Cập nhật nhân sự thành công"));
    }

    /**
     * Admin bổ nhiệm nhân viên làm Quản lý (MANAGER) kèm phân quyền trong giới hạn hệ thống,
     * hoặc miễn nhiệm Quản lý về lại Nhân viên (EMPLOYEE).
     * PATCH /api/v1/users/{id}/appoint
     */
    @PatchMapping("/{id}/appoint")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> appointOrDemoteManager(
            @PathVariable UUID id,
            @Valid @RequestBody AppointManagerRequest request
    ) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân sự", "id", id));

        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("Không thể thay đổi quyền hạn của Quản trị viên tối cao (ADMIN)");
        }
        if (user.getRole() == Role.CUSTOMER) {
            throw new BadRequestException("Không thể bổ nhiệm tài khoản Khách hàng làm Quản lý");
        }

        Role targetRole = request.getRole();
        if (targetRole != Role.MANAGER && targetRole != Role.EMPLOYEE) {
            throw new BadRequestException("Chức vụ bổ nhiệm chỉ hỗ trợ MANAGER (Quản lý) hoặc EMPLOYEE (Nhân viên)");
        }

        String storedPermissions = resolvePermissionsForRole(targetRole, request.getPermissions());
        user.setRole(targetRole);
        user.setPermissions(storedPermissions);

        User saved = userRepository.save(user);
        String msg = targetRole == Role.MANAGER
                ? "Đã bổ nhiệm '" + saved.getName() + "' làm Quản lý với " + saved.getPermissionList().size() + " quyền hạn"
                : "Đã chuyển '" + saved.getName() + "' về vai trò Nhân viên";
        log.info("Admin {} chức vụ cho {}: role={}, perms={}",
                targetRole == Role.MANAGER ? "bổ nhiệm" : "miễn nhiệm",
                saved.getUsername(), saved.getRole(), saved.getPermissions());

        return ResponseEntity.ok(ApiResponse.ok(UserResponse.fromEntity(saved), msg));
    }

    /**
     * Đổi nhanh trạng thái nhân viên (ACTIVE <-> INACTIVE)
     * PATCH /api/v1/users/{id}/toggle-status
     */
    @PatchMapping("/{id}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> toggleStatus(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân sự", "id", id));

        if (authentication != null && user.getUsername().equals(authentication.getName())) {
            throw new BadRequestException("Không thể tự khóa tài khoản Quản trị viên đang đăng nhập");
        }

        user.setStatus(user.getStatus() == UserStatus.ACTIVE ? UserStatus.INACTIVE : UserStatus.ACTIVE);
        User updated = userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.ok(
                UserResponse.fromEntity(updated),
                "Đã chuyển trạng thái thành: " + updated.getStatus()
        ));
    }

    /**
     * Xóa nhân viên theo ID
     * DELETE /api/v1/users/{id}
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân sự", "id", id));

        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("Không thể xóa tài khoản Quản trị viên (ADMIN)");
        }
        if (authentication != null && user.getUsername().equals(authentication.getName())) {
            throw new BadRequestException("Không thể tự xóa tài khoản đang đăng nhập");
        }

        userRepository.delete(user);
        log.info("Admin đã xóa nhân sự ID: {}", id);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa nhân viên thành công"));
    }

    private String resolvePermissionsForRole(Role role, List<String> requestedPermissions) {
        if (role != Role.MANAGER) {
            return null;
        }
        String stored = ManagerPermission.toStorageString(requestedPermissions);
        if (stored == null || stored.isBlank()) {
            throw new BadRequestException("Khi bổ nhiệm Quản lý (MANAGER), Admin phải chọn ít nhất 1 quyền hạn trong giới hạn hệ thống");
        }
        return stored;
    }
}
