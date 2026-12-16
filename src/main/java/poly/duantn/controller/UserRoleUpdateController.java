package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.RoleResponse;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.RoleDefinitionRepository;
import poly.duantn.repository.RolePermissionRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.PermissionBroadcastService;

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
    public ResponseEntity<ApiResponse<Void>> updateUserRoles(
            @PathVariable UUID userId,
            @RequestBody Map<String, Object> payload
    ) {
        @SuppressWarnings("unchecked")
        List<String> roleIds = (List<String>) payload.get("roleIds");
        
        if (roleIds == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("roleIds không được null"));
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "id", userId));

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

        // Clear cache and broadcast update
        authorizationService.invalidate(userId);
        permissionBroadcastService.broadcastPermissionUpdate(userId);

        log.info("✅ Đã cập nhật vai trò cho user {} - Broadcasted WebSocket update", userId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Cập nhật vai trò thành công"));
    }
}
