package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.UserService;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Phase 6B - P6B-5: API quản lý Vai trò (Role), Danh mục Quyền và Gán/Thu hồi Vai trò.
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class RoleController {

    private static final Set<String> SYSTEM_ROLE_CODES = Set.of(
            "OWNER", "ADMIN", "ACCOUNTANT", "CSKH", "SHIPPER", "CUSTOMER", "WAREHOUSE", "EMPLOYEE"
    );

    private static final Set<PermissionCode> PRIVILEGED_ADMIN_PERMISSIONS = EnumSet.of(
            PermissionCode.ROLE_CREATE,
            PermissionCode.ROLE_UPDATE,
            PermissionCode.ROLE_ASSIGN,
            PermissionCode.USER_DISABLE
    );

    private final RoleDefinitionRepository roleDefinitionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RolePermissionScopeRepository rolePermissionScopeRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuthorizationService authorizationService;
    private final UserService userService;
    private final poly.duantn.service.PermissionBroadcastService permissionBroadcastService;

    @GetMapping("/api/v1/permissions")
    @RequirePermission(PermissionCode.PERMISSION_CATALOG_VIEW)
    public ResponseEntity<ApiResponse<List<PermissionCatalogItem>>> getPermissionCatalog() {
        List<PermissionCatalogItem> catalog = Arrays.stream(PermissionCode.values())
                .map(PermissionCatalogItem::fromEnum)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok(catalog, "Lấy danh mục quyền thành công"));
    }

    @GetMapping("/api/v1/roles")
    @RequirePermission(PermissionCode.ROLE_VIEW)
    public ResponseEntity<ApiResponse<List<RoleResponse>>> getAllRoles() {
        List<RoleDefinition> roles = roleDefinitionRepository.findAll().stream()
                .filter(RoleDefinition::isActive)
                .collect(Collectors.toList());
        List<RoleResponse> response = roles.stream().map(role -> {
            Set<PermissionCode> perms = rolePermissionRepository.findByRoleId(role.getId()).stream()
                    .map(rp -> rp.getPermissionCode())
                    .collect(Collectors.toSet());
            return RoleResponse.fromEntity(role, perms);
        }).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok(response, "Lấy danh sách vai trò thành công"));
    }

    @PostMapping("/api/v1/roles")
    @RequirePermission(PermissionCode.ROLE_CREATE)
    @Audit(action = "ROLE_CREATE", entity = "RoleDefinition")
    public ResponseEntity<ApiResponse<RoleResponse>> createRole(@Valid @RequestBody RoleRequest request) {
        String code = request.getCode().trim().toUpperCase();
        Authentication currentAuth = SecurityContextHolder.getContext().getAuthentication();

        if (isOwnerImpersonationCode(code)) {
            if (currentAuth != null && !isOwner(currentAuth)) {
                throw new AccessDeniedException("Không được phép tạo mã vai trò trùng hoặc mạo danh OWNER");
            }
            throw new BadRequestException("Mã vai trò '" + code + "' thuộc nhóm bảo vệ OWNER, không thể tạo mới");
        }
        enforcePrivilegeEscalationGuard(currentAuth, null, request.getPermissions());

        if (roleDefinitionRepository.existsByCode(code)) {
            throw new BadRequestException("Mã vai trò '" + code + "' đã tồn tại");
        }
        RoleDefinition role = RoleDefinition.builder()
                .code(code)
                .name(request.getName().trim())
                .description(request.getDescription())
                .systemRole(false)
                .build();
        RoleDefinition saved = roleDefinitionRepository.save(role);

        Set<PermissionCode> perms = request.getPermissions();
        if (perms != null && !perms.isEmpty()) {
            for (PermissionCode p : perms) {
                rolePermissionRepository.save(poly.duantn.entity.RolePermission.builder()
                        .role(saved)
                        .permissionCode(p)
                        .build());
            }
        }
        authorizationService.invalidateAll();
        log.info("Tạo vai trò mới {} ({})", saved.getCode(), saved.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(RoleResponse.fromEntity(saved, perms), "Tạo vai trò thành công"));
    }

    @PutMapping("/api/v1/roles/{id}")
    @RequirePermission(PermissionCode.ROLE_UPDATE)
    @Audit(action = "ROLE_UPDATE", entity = "RoleDefinition")
    @Transactional
    public ResponseEntity<ApiResponse<RoleResponse>> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody RoleRequest request
    ) {
        RoleDefinition role = roleDefinitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vai trò", "id", id));

        Authentication currentAuth = SecurityContextHolder.getContext().getAuthentication();
        enforcePrivilegeEscalationGuard(currentAuth, role, request.getPermissions());

        String normalizedReqCode = request.getCode().trim().toUpperCase();
        if (role.isSystemRole() && !role.getCode().equals(normalizedReqCode)) {
            throw new BadRequestException("Không được đổi mã của vai trò hệ thống");
        }
        if (!role.isSystemRole() && isOwnerImpersonationCode(normalizedReqCode)) {
            throw new AccessDeniedException("Không được phép đổi mã vai trò thành mạo danh OWNER");
        }

        role.setName(request.getName().trim());
        role.setDescription(request.getDescription());
        RoleDefinition saved = roleDefinitionRepository.save(role);

        if (request.getPermissions() != null) {
            rolePermissionRepository.deleteByRoleId(saved.getId());
            for (PermissionCode p : request.getPermissions()) {
                rolePermissionRepository.save(poly.duantn.entity.RolePermission.builder()
                        .role(saved)
                        .permissionCode(p)
                        .build());
            }
        }

        authorizationService.invalidateAll();
        Set<PermissionCode> perms = rolePermissionRepository.findByRoleId(saved.getId()).stream()
                .map(poly.duantn.entity.RolePermission::getPermissionCode)
                .collect(Collectors.toSet());

        // Broadcast to all users with this role
        permissionBroadcastService.broadcastPermissionUpdateToAll();

        log.info("Cập nhật vai trò {} ({}) - Broadcasted to all users", saved.getCode(), saved.getName());
        return ResponseEntity.ok(ApiResponse.ok(RoleResponse.fromEntity(saved, perms), "Cập nhật vai trò thành công"));
    }

    @DeleteMapping("/api/v1/roles/{id}")
    @RequirePermission(PermissionCode.ROLE_UPDATE)
    @Audit(action = "ROLE_DELETE", entity = "RoleDefinition")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteRole(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        return deactivateOrDeleteRole(id, authentication);
    }

    @PatchMapping("/api/v1/roles/{id}/deactivate")
    @RequirePermission(PermissionCode.ROLE_UPDATE)
    @Audit(action = "ROLE_DELETE", entity = "RoleDefinition")
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> deactivateRole(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        return deactivateOrDeleteRole(id, authentication);
    }

    private ResponseEntity<ApiResponse<Map<String, Object>>> deactivateOrDeleteRole(
            UUID id,
            Authentication authentication
    ) {
        if (!isOwner(authentication)) {
            throw new AccessDeniedException("Chỉ chủ hệ thống (OWNER) mới được xóa hoặc ngừng hoạt động vai trò");
        }

        RoleDefinition role = roleDefinitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vai trò", "id", id));

        String normalizedCode = role.getCode() != null ? role.getCode().trim().toUpperCase() : "";
        if (role.isSystemRole() || role.isProtectedRole() || SYSTEM_ROLE_CODES.contains(normalizedCode)) {
            throw new BadRequestException("Không thể xóa hoặc ngừng hoạt động vai trò hệ thống (" + normalizedCode + ")");
        }

        if (userRoleRepository.countActiveByRoleId(id) > 0) {
            throw new BadRequestException("Vai trò đang được gán cho người dùng hoạt động. Vui lòng thu hồi trước khi xóa.");
        }

        boolean hasUserRoleHistory = userRoleRepository.existsByRoleId(id);
        boolean hasAuditHistory = auditLogRepository != null
                && auditLogRepository.existsByEntityTypeAndEntityId("RoleDefinition", id);
        boolean hasScopeHistory = !rolePermissionScopeRepository.findByRoleId(id).isEmpty();

        String action;
        String message;
        if (hasUserRoleHistory || hasAuditHistory || hasScopeHistory) {
            role.setActive(false);
            roleDefinitionRepository.save(role);
            action = "DEACTIVATED";
            message = "Đã ngừng hoạt động vai trò tùy chỉnh '" + role.getName() + "' (giữ lại lịch sử hệ thống)";
            log.info("Soft-deleted custom role {} ({})", normalizedCode, id);
        } else {
            rolePermissionRepository.deleteByRoleId(id);
            roleDefinitionRepository.delete(role);
            action = "DELETED";
            message = "Đã xóa vĩnh viễn vai trò tùy chỉnh '" + role.getName() + "'";
            log.info("Hard-deleted custom role {} ({})", normalizedCode, id);
        }

        authorizationService.invalidateAll();
        permissionBroadcastService.broadcastPermissionUpdateToAll();

        return ResponseEntity.ok(ApiResponse.ok(
                Map.of("id", id, "code", normalizedCode, "action", action),
                message
        ));
    }

    @PostMapping("/api/v1/users/{userId}/roles")
    @RequirePermission(PermissionCode.ROLE_ASSIGN)
    @Audit(action = "USER_ROLE_ASSIGN", entity = "UserRole")
    public ResponseEntity<ApiResponse<Void>> assignRoleToUser(
            @PathVariable UUID userId,
            @Valid @RequestBody UserRoleRequest request,
            Authentication authentication
    ) {
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "id", userId));
        RoleDefinition role = roleDefinitionRepository.findById(request.getRoleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vai trò", "id", request.getRoleId()));

        // Guard BR-024: chỉ OWNER được cấp/thu vai trò OWNER hoặc thao tác trên tài khoản OWNER
        if (("OWNER".equals(role.getCode()) || isOwnerUser(targetUser)) && !isOwner(authentication)) {
            throw new AccessDeniedException("Chỉ chủ hệ thống (OWNER) mới có quyền cấp hoặc thay đổi vai trò OWNER");
        }

        boolean activeExists = userRoleRepository.existsByUserIdAndRoleIdAndRevokedAtIsNull(
                userId, request.getRoleId());
        if (activeExists) {
            throw new BadRequestException("Người dùng đã có vai trò này đang hoạt động");
        }

        if ("OWNER".equals(role.getCode()) && hasOtherActiveOwner(userId, role.getId())) {
            throw new BadRequestException("Hệ thống chỉ cho phép duy nhất 1 tài khoản Chủ cửa hàng (OWNER).");
        }

        UserRole userRole = UserRole.builder()
                .user(targetUser)
                .role(role)
                .validFrom(request.getValidFrom() != null ? request.getValidFrom() : LocalDateTime.now())
                .validTo(request.getValidTo())
                .reason(request.getReason())
                .build();
        userRoleRepository.save(userRole);

        authorizationService.invalidate(userId);
        userService.revokeSessions(userId);
        
        // Broadcast permission update to this user
        permissionBroadcastService.broadcastPermissionUpdate(userId);
        
        log.info("Đã gán vai trò {} cho user {} - Broadcasted update", role.getCode(), targetUser.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(null, "Gán vai trò cho người dùng thành công"));
    }

    @DeleteMapping("/api/v1/users/{userId}/roles/{roleId}")
    @RequirePermission(PermissionCode.ROLE_ASSIGN)
    @Audit(action = "USER_ROLE_REVOKE", entity = "UserRole")
    public ResponseEntity<ApiResponse<Void>> revokeRoleFromUser(
            @PathVariable UUID userId,
            @PathVariable UUID roleId,
            Authentication authentication
    ) {
        RoleDefinition role = roleDefinitionRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vai trò", "id", roleId));
        User targetUser = userRepository.findById(userId).orElse(null);

        // Guard BR-024: thu hồi OWNER hoặc sửa vai trò của tài khoản OWNER
        if (("OWNER".equals(role.getCode()) || isOwnerUser(targetUser)) && !isOwner(authentication)) {
            throw new AccessDeniedException("Chỉ chủ hệ thống (OWNER) mới có quyền thu hồi vai trò của tài khoản OWNER");
        }
        if ("OWNER".equals(role.getCode())) {
            long activeOwners = userRoleRepository.countActiveByRoleId(roleId);
            if (activeOwners <= 1) {
                throw new BadRequestException("Không thể thu hồi vai trò của chủ hệ thống (OWNER) cuối cùng");
            }
        }

        List<UserRole> activeUserRoles = userRoleRepository.findActiveByUserId(userId, LocalDateTime.now());
        UserRole targetUserRole = activeUserRoles.stream()
                .filter(ur -> ur.getRole() != null && ur.getRole().getId().equals(roleId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Liên kết UserRole đang hoạt động", "roleId", roleId));

        targetUserRole.setRevokedAt(LocalDateTime.now());
        userRoleRepository.save(targetUserRole);

        authorizationService.invalidate(userId);
        userService.revokeSessions(userId);
        
        // Broadcast permission update to this user
        permissionBroadcastService.broadcastPermissionUpdate(userId);
        
        log.info("Đã thu hồi vai trò {} khỏi user {} - Broadcasted update", role.getCode(), userId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Thu hồi vai trò thành công"));
    }

    private boolean isOwnerUser(User user) {
        if (user == null) {
            return false;
        }
        if (user.getRole() == Role.OWNER) {
            return true;
        }
        if (user.getId() != null) {
            Set<String> codes = authorizationService.getRoleCodes(user.getId());
            if (codes != null && codes.contains("OWNER")) {
                return true;
            }
            return userRoleRepository.findActiveByUserId(user.getId(), LocalDateTime.now()).stream()
                    .anyMatch(ur -> ur.getRole() != null && "OWNER".equals(ur.getRole().getCode()));
        }
        return false;
    }

    private boolean hasOtherActiveOwner(UUID targetUserId, UUID ownerRoleId) {
        LocalDateTime now = LocalDateTime.now();
        List<UUID> activeRbacOwners = userRoleRepository.findActiveUserIdsByRoleCode("OWNER", now);
        if (activeRbacOwners != null && activeRbacOwners.stream().anyMatch(id -> !id.equals(targetUserId))) {
            return true;
        }
        boolean targetHasActiveRbacOwner = userRoleRepository.findActiveByUserId(targetUserId, now).stream()
                .anyMatch(ur -> ur.getRole() != null && "OWNER".equals(ur.getRole().getCode()));
        if (!targetHasActiveRbacOwner && ownerRoleId != null && userRoleRepository.countActiveByRoleId(ownerRoleId) > 0) {
            return true;
        }
        List<User> legacyOwners = userRepository.findByRole(Role.OWNER);
        return legacyOwners != null && legacyOwners.stream()
                .anyMatch(u -> u.getStatus() == UserStatus.ACTIVE
                        && u.getId() != null
                        && !u.getId().equals(targetUserId));
    }

    private boolean isOwnerImpersonationCode(String normalizedCode) {
        if (normalizedCode == null || normalizedCode.isBlank()) {
            return false;
        }
        return "OWNER".equals(normalizedCode)
                || "ROLE_OWNER".equals(normalizedCode)
                || normalizedCode.contains("OWNER");
    }

    private void enforcePrivilegeEscalationGuard(Authentication auth,
                                                 RoleDefinition targetRole,
                                                 Set<PermissionCode> requestedPerms) {
        if (auth == null || isOwner(auth)) {
            return;
        }
        if (targetRole != null) {
            String targetCode = targetRole.getCode() != null ? targetRole.getCode().trim().toUpperCase() : "";
            if ("OWNER".equals(targetCode) || "ADMIN".equals(targetCode) || targetRole.isProtectedRole()) {
                throw new AccessDeniedException("Chỉ chủ hệ thống (OWNER) mới được chỉnh sửa vai trò " + targetCode);
            }
        }
        if (requestedPerms != null && !requestedPerms.isEmpty()) {
            boolean hasPrivileged = requestedPerms.stream().anyMatch(PRIVILEGED_ADMIN_PERMISSIONS::contains);
            boolean hasAllCatalog = requestedPerms.size() >= PermissionCode.values().length;
            if (hasPrivileged || hasAllCatalog) {
                throw new AccessDeniedException(
                        "Chỉ chủ hệ thống (OWNER) mới được cấp các quyền quản trị nhạy cảm (ROLE_CREATE, ROLE_UPDATE, ROLE_ASSIGN, USER_DISABLE) hoặc toàn bộ quyền hệ thống");
            }
        }
    }

    private boolean isOwner(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_OWNER".equals(a.getAuthority()) || "OWNER".equals(a.getAuthority()));
    }
}
