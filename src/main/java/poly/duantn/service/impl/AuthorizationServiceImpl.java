package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import poly.duantn.entity.RolePermission;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.repository.RolePermissionRepository;
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.service.AuthorizationService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Phase 6A - P6A-2: Triển khai phân giải quyền + cache trong bộ nhớ (không dùng
 * thư viện cache ngoài để giữ {@code pom.xml} gọn).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthorizationServiceImpl implements AuthorizationService {

    private static final Duration CACHE_TTL = Duration.ofSeconds(60);

    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    private final Map<UUID, CachedPermissions> cache = new ConcurrentHashMap<>();

    @Override
    public Set<PermissionCode> getPermissions(UUID userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        return resolve(userId).permissions();
    }

    @Override
    public boolean has(UUID userId, PermissionCode code) {
        if (userId == null || code == null) {
            return false;
        }
        return resolve(userId).permissions().contains(code);
    }

    @Override
    public Set<String> getAuthorityStrings(UUID userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        CachedPermissions resolved = resolve(userId);
        Set<String> authorities = new LinkedHashSet<>();
        resolved.roleCodes().forEach(code -> authorities.add("ROLE_" + code));
        resolved.permissions().forEach(permission -> authorities.add(permission.authority()));
        return authorities;
    }

    @Override
    public Set<String> getRoleCodes(UUID userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        return resolve(userId).roleCodes();
    }

    @Override
    public Map<String, String> getRoleDisplayMap(UUID userId) {
        if (userId == null) {
            return Collections.emptyMap();
        }
        return resolve(userId).roleDisplayMap();
    }

    @Override
    public void invalidate(UUID userId) {
        if (userId != null) {
            cache.remove(userId);
        }
    }

    @Override
    public void invalidateAll() {
        cache.clear();
    }

    private CachedPermissions resolve(UUID userId) {
        long nowMs = System.currentTimeMillis();
        CachedPermissions cached = cache.get(userId);
        if (cached != null && cached.expiresAtMs() > nowMs) {
            return cached;
        }

        List<UserRole> activeRoles = userRoleRepository.findActiveByUserId(userId, LocalDateTime.now());
        Set<String> roleCodes;
        Map<String, String> roleDisplayMap;
        Set<PermissionCode> permissions;

        if (activeRoles == null || activeRoles.isEmpty()) {
            roleCodes = Collections.emptySet();
            roleDisplayMap = Collections.emptyMap();
            permissions = Collections.emptySet();
        } else {
            Map<String, String> displayBuilder = new LinkedHashMap<>();
            for (UserRole ur : activeRoles) {
                if (ur.getRole() == null || ur.getRole().getCode() == null || ur.getRole().getCode().isBlank()) {
                    continue;
                }
                String code = ur.getRole().getCode().trim();
                String name = ur.getRole().getName();
                displayBuilder.putIfAbsent(code, (name != null && !name.isBlank()) ? name.trim() : code);
            }
            roleDisplayMap = Collections.unmodifiableMap(displayBuilder);
            roleCodes = Collections.unmodifiableSet(new LinkedHashSet<>(displayBuilder.keySet()));

            Set<UUID> roleIds = activeRoles.stream()
                    .map(UserRole::getRole)
                    .filter(java.util.Objects::nonNull)
                    .map(role -> role.getId())
                    .filter(java.util.Objects::nonNull)
                    .collect(Collectors.toSet());

            if (roleIds.isEmpty()) {
                permissions = Collections.emptySet();
            } else {
                permissions = rolePermissionRepository.findByRoleIdIn(roleIds).stream()
                        .map(RolePermission::getPermissionCode)
                        .filter(java.util.Objects::nonNull)
                        .collect(Collectors.collectingAndThen(
                                Collectors.toCollection(LinkedHashSet::new),
                                Collections::unmodifiableSet));
            }
        }

        CachedPermissions resolved = new CachedPermissions(
                permissions, roleCodes, roleDisplayMap, nowMs + CACHE_TTL.toMillis());
        cache.put(userId, resolved);
        log.debug("Đã nạp quyền cho user {}: {} quyền, {} vai trò",
                userId, permissions.size(), roleCodes.size());
        return resolved;
    }

    private record CachedPermissions(Set<PermissionCode> permissions,
                                     Set<String> roleCodes,
                                     Map<String, String> roleDisplayMap,
                                     long expiresAtMs) {
    }
}
