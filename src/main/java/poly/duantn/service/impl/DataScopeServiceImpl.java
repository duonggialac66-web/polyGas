package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerPortfolio;
import poly.duantn.entity.RolePermissionScope;
import poly.duantn.entity.User;
import poly.duantn.entity.UserRole;
import poly.duantn.entity.enums.DataScope;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.repository.CustomerPortfolioRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.RolePermissionScopeRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.DataScopeService;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Phase 6B - P6B-1: Triển khai phân giải data scope.
 *
 * <p>Nguyên tắc:</p>
 * <ul>
 *   <li>OWNER luôn {@link DataScope#STORE_ALL}.</li>
 *   <li>Quyền không có cấu hình scope → mặc định toàn cửa hàng (tương thích ngược).</li>
 *   <li>Nhiều vai trò → chọn scope rộng nhất cho quyền đó.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DataScopeServiceImpl implements DataScopeService {

    private final AuthorizationService authorizationService;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionScopeRepository rolePermissionScopeRepository;
    private final CustomerPortfolioRepository customerPortfolioRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    @Override
    public DataScope currentScope(PermissionCode permission) {
        return scopeFor(currentUserId(), permission);
    }

    @Override
    public DataScope scopeFor(UUID userId, PermissionCode permission) {
        if (userId == null || permission == null) {
            return DataScope.STORE_ALL;
        }
        if (authorizationService.getRoleCodes(userId).contains("OWNER")) {
            return DataScope.STORE_ALL;
        }

        List<UserRole> activeRoles = userRoleRepository.findActiveByUserId(userId, LocalDateTime.now());
        if (activeRoles == null || activeRoles.isEmpty()) {
            return DataScope.STORE_ALL;
        }

        List<UUID> roleIds = activeRoles.stream()
                .map(UserRole::getRole)
                .filter(java.util.Objects::nonNull)
                .map(role -> role.getId())
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (roleIds.isEmpty()) {
            return DataScope.STORE_ALL;
        }

        List<RolePermissionScope> scopes =
                rolePermissionScopeRepository.findByRoleIdInAndPermissionCode(roleIds, permission);
        if (scopes == null || scopes.isEmpty()) {
            return DataScope.STORE_ALL;
        }

        return scopes.stream()
                .map(RolePermissionScope::getDataScope)
                .filter(java.util.Objects::nonNull)
                .min(Comparator.comparingInt(DataScope::getBreadth))
                .orElse(DataScope.STORE_ALL);
    }

    @Override
    public boolean isStoreWide(PermissionCode permission) {
        return currentScope(permission) == DataScope.STORE_ALL;
    }

    @Override
    public boolean isPortfolioScoped(PermissionCode permission) {
        return currentScope(permission) == DataScope.CUSTOMER_PORTFOLIO;
    }

    @Override
    public boolean canAccessCustomer(UUID customerId, PermissionCode permission) {
        if (customerId == null) {
            return false;
        }
        return switch (currentScope(permission)) {
            case STORE_ALL, BRANCH_ASSIGNED, WAREHOUSE_ASSIGNED -> true;
            case CUSTOMER_PORTFOLIO -> {
                UUID userId = currentUserId();
                yield userId != null
                        && customerPortfolioRepository.existsActive(customerId, userId, LocalDateTime.now());
            }
            case ASSIGNED_RECORDS, OWN_CREATED -> false;
        };
    }

    @Override
    public boolean canAccessAssignedRecord(UUID assignedUserId, PermissionCode permission) {
        DataScope scope = currentScope(permission);
        if (scope == DataScope.ASSIGNED_RECORDS || scope == DataScope.OWN_CREATED) {
            UUID userId = currentUserId();
            return userId != null && userId.equals(assignedUserId);
        }
        return true;
    }

    @Override
    @Transactional
    public void bindCurrentUserToPortfolio(UUID customerId) {
        if (customerId == null || !isPortfolioScoped(PermissionCode.CUSTOMER_VIEW)) {
            return;
        }
        UUID userId = currentUserId();
        if (userId == null) {
            return;
        }
        if (customerPortfolioRepository.existsActive(customerId, userId, LocalDateTime.now())) {
            return;
        }
        User sales = userRepository.findById(userId).orElse(null);
        Customer customer = customerRepository.findById(customerId).orElse(null);
        if (sales == null || customer == null) {
            return;
        }
        customerPortfolioRepository.save(CustomerPortfolio.builder()
                .customer(customer)
                .salesUser(sales)
                .assignedBy(sales)
                .validFrom(LocalDateTime.now())
                .assignedAt(LocalDateTime.now())
                .reason("Tự động gán khi tạo khách hàng")
                .build());
        log.info("DataScope: gán khách {} vào portfolio của sales {}", customerId, sales.getUsername());
    }

    @Override
    public UUID currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        String username = resolveUsername(authentication);
        if (username == null || username.isBlank() || "anonymousUser".equals(username)) {
            return null;
        }
        return userRepository.findByUsername(username)
                .map(User::getId)
                .orElse(null);
    }

    private String resolveUsername(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername();
        }
        if (principal instanceof String text) {
            return text;
        }
        return authentication.getName();
    }
}
