package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.RoleResponse;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.RoleDefinitionRepository;
import poly.duantn.repository.RolePermissionRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.PermissionBroadcastService;
import poly.duantn.service.UserService;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for updating user roles dynamically
 * Allows admin to assign/update multiple roles to a user without revoke/assign pattern
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
public class UserRoleUpdateController {

    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final RoleDefinitionRepository roleDefinitionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final AuthorizationService authorizationService;
    private final PermissionBroadcastService permissionBroadcastService;
    private final UserService userService;

    /**
     * Get user's assigned roles (UserRole table)
     * GET /api/v1/users/{userId}/roles
     */
    @GetMapping("/{userId}/roles")
    @RequirePermission(PermissionCode.USER_VIEW)
    public ResponseEntity<ApiResponse<List<RoleResponse>>> getUserRoles(
            @PathVariable UUID userId
    ) {
        List<UserRole> userRoles = userRoleRepository.findActiveByUserId(userId, LocalDateTime.now());
        List<RoleResponse> responses = userRoles.stream()
                .map(ur -> {
                    RoleDefinition role = ur.getRole();
                    if (role == null) return null;
                    
                    // Load permissions for this role
                    Set<PermissionCode> perms = rolePermissionRepository.findByRoleId(role.getId()).stream()
                            .map(rp -> rp.getPermissionCode())
                            .collect(Collectors.toSet());
                    
                    return RoleResponse.fromEntity(role, perms);
                })
                .filter(r -> r != null)
                .collect(Collectors.toList());
        
        log.info("Loaded {} roles for user {}", responses.size(), userId);
        return ResponseEntity.ok(ApiResponse.ok(responses, "Lấy danh sách vai trò thành công"));
    }

    /**
     * Update user's roles (replace all current roles with new ones)
     * PUT /api/v1/users/{userId}/roles
     * Body: { "roleIds": ["uuid1", "uuid2", ...] }
     * 
     * This endpoint allows flexible role assignment without revoke/assign pattern
     */
    @PutMapping("/{userId}/roles")
    @RequirePermission(PermissionCode.ROLE_ASSIGN)
    @Audit(action = "USER_ROLE_UPDATE", entity = "UserRole")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> updateUserRoles(
            @PathVariable UUID userId,
            @RequestBody Map<String, Object> payload,
            Authentication authentication
    ) {
        @SuppressWarnings("unchecked")
        List<String> roleIds = (List<String>) payload.get("roleIds");
        
        if (roleIds == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("roleIds không được null"));
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "id", userId));
        if (user.getRole() == Role.CUSTOMER) {
            throw new BadRequestException("Tài khoản khách hàng (CUSTOMER) được quản lý riêng, không gán vai trò nhân viên");
        }

        // Get current active roles
        List<UserRole> currentRoles = userRoleRepository.findActiveByUserId(userId, LocalDateTime.now());
        Set<UUID> currentRoleIds = currentRoles.stream()
                .map(ur -> ur.getRole().getId())
                .collect(Collectors.toSet());

        // Convert new role IDs to UUIDs
        Set<UUID> newRoleIds = roleIds.stream()
                .map(UUID::fromString)
                .collect(Collectors.toSet());

        // Find roles to revoke (in current but not in new)
        Set<UUID> toRevoke = new HashSet<>(currentRoleIds);
        toRevoke.removeAll(newRoleIds);

        // Find roles to add (in new but not in current)
        Set<UUID> toAdd = new HashSet<>(newRoleIds);
        toAdd.removeAll(currentRoleIds);

        boolean callerIsOwner = isOwner(authentication);
        boolean targetIsOwner = isOwnerUser(user, currentRoles);
        if (targetIsOwner && !callerIsOwner) {
            throw new AccessDeniedException("Chỉ chủ hệ thống (OWNER) mới có quyền thay đổi vai trò của tài khoản OWNER");
        }

        // Kiểm tra guard BR-024 trước khi thay đổi
        for (UserRole ur : currentRoles) {
            if (toRevoke.contains(ur.getRole().getId()) && "OWNER".equals(ur.getRole().getCode())) {
                if (!callerIsOwner) {
                    throw new AccessDeniedException("Chỉ chủ hệ thống (OWNER) mới có quyền thu hồi vai trò OWNER");
                }
                long activeOwners = userRoleRepository.countActiveByRoleId(ur.getRole().getId());
                if (activeOwners <= 1) {
                    throw new BadRequestException("Không thể thu hồi vai trò của chủ hệ thống (OWNER) cuối cùng");
                }
            }
        }
        for (UUID roleId : toAdd) {
            RoleDefinition targetRole = roleDefinitionRepository.findById(roleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Vai trò", "id", roleId));
            if ("CUSTOMER".equals(targetRole.getCode())) {
                throw new BadRequestException("Không thể gán vai trò CUSTOMER cho nhân sự nội bộ");
            }
            if ("OWNER".equals(targetRole.getCode())) {
                if (!callerIsOwner) {
                    throw new AccessDeniedException("Chỉ chủ hệ thống (OWNER) mới có quyền cấp vai trò OWNER");
                }
                if (hasOtherActiveOwner(userId, targetRole.getId(), currentRoles)) {
                    throw new BadRequestException("Hệ thống chỉ cho phép duy nhất 1 tài khoản Chủ cửa hàng (OWNER).");
                }
            }
        }

        log.info("User {} role update: current={}, new={}, toRevoke={}, toAdd={}", 
                userId, currentRoleIds.size(), newRoleIds.size(), toRevoke.size(), toAdd.size());

        // Revoke roles that are no longer assigned
        for (UserRole ur : currentRoles) {
            if (toRevoke.contains(ur.getRole().getId())) {
                ur.setRevokedAt(LocalDateTime.now());
                userRoleRepository.save(ur);
                log.info("Revoked role {} from user {}", ur.getRole().getCode(), userId);
            }
        }

        // Add new roles
        for (UUID roleId : toAdd) {
            RoleDefinition role = roleDefinitionRepository.findById(roleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Vai trò", "id", roleId));

            UserRole userRole = UserRole.builder()
                    .user(user)
                    .role(role)
                    .validFrom(LocalDateTime.now())
                    .reason("Cập nhật phân quyền linh hoạt")
                    .build();
            userRoleRepository.save(userRole);
            log.info("Assigned role {} to user {}", role.getCode(), userId);
        }

        // Clear cache, vô hiệu hóa phiên cũ nếu thay đổi vai trò và broadcast real-time
        authorizationService.invalidate(userId);
        if (!toRevoke.isEmpty() || !toAdd.isEmpty()) {
            userService.revokeSessions(userId);
        }
        permissionBroadcastService.broadcastPermissionUpdate(userId);

        log.info("✅ Đã cập nhật vai trò cho user {} - Broadcasted WebSocket update", userId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Cập nhật vai trò thành công"));
    }

    private boolean isOwnerUser(User user, List<UserRole> currentRoles) {
        if (user == null) {
            return false;
        }
        if (user.getRole() == Role.OWNER) {
            return true;
        }
        if (currentRoles != null && currentRoles.stream()
                .anyMatch(ur -> ur.getRole() != null && "OWNER".equals(ur.getRole().getCode()))) {
            return true;
        }
        if (authorizationService != null && user.getId() != null) {
            Set<String> codes = authorizationService.getRoleCodes(user.getId());
            return codes != null && codes.contains("OWNER");
        }
        return false;
    }

    private boolean hasOtherActiveOwner(UUID targetUserId, UUID ownerRoleId, List<UserRole> currentRoles) {
        LocalDateTime now = LocalDateTime.now();
        List<UUID> activeRbacOwners = userRoleRepository.findActiveUserIdsByRoleCode("OWNER", now);
        if (activeRbacOwners != null && activeRbacOwners.stream().anyMatch(id -> !id.equals(targetUserId))) {
            return true;
        }
        boolean targetAlreadyHasRbacOwner = currentRoles != null && currentRoles.stream()
                .anyMatch(ur -> ur.getRole() != null && "OWNER".equals(ur.getRole().getCode()));
        if (!targetAlreadyHasRbacOwner && ownerRoleId != null && userRoleRepository.countActiveByRoleId(ownerRoleId) > 0) {
            return true;
        }
        List<User> legacyOwners = userRepository.findByRole(Role.OWNER);
        return legacyOwners != null && legacyOwners.stream()
                .anyMatch(u -> u.getStatus() == UserStatus.ACTIVE
                        && u.getId() != null
                        && !u.getId().equals(targetUserId));
    }

    private boolean isOwner(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_OWNER".equals(a.getAuthority()) || "OWNER".equals(a.getAuthority()));
    }
}
