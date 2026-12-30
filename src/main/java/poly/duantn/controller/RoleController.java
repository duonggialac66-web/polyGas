package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.UserService;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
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

    private final RoleDefinitionRepository roleDefinitionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RolePermissionScopeRepository rolePermissionScopeRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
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

        if (role.isSystemRole() && !role.getCode().equals(request.getCode().trim().toUpperCase())) {
            throw new BadRequestException("Không được đổi mã của vai trò hệ thống");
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

        // Guard BR-024: chỉ OWNER được cấp/thu vai trò OWNER
        if (role.getCode().equals("OWNER") && !isOwner(authentication)) {
            throw new BadRequestException("Chỉ chủ hệ thống (OWNER) mới có quyền cấp vai trò OWNER");
        }

        boolean activeExists = userRoleRepository.existsByUserIdAndRoleIdAndRevokedAtIsNull(
                userId, request.getRoleId());
        if (activeExists) {
            throw new BadRequestException("Người dùng đã có vai trò này đang hoạt động");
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

        // Guard BR-024: thu hồi OWNER
        if (role.getCode().equals("OWNER")) {
            if (!isOwner(authentication)) {
                throw new BadRequestException("Chỉ chủ hệ thống (OWNER) mới có quyền thu hồi vai trò OWNER");
            }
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

    private boolean isOwner(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_OWNER".equals(a.getAuthority()) || "OWNER".equals(a.getAuthority()));
    }
}
