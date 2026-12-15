package poly.duantn.phase6b;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerPortfolio;
import poly.duantn.entity.RoleDefinition;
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
import poly.duantn.service.impl.DataScopeServiceImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Phase 6B - P6B-7: Kiểm thử phân giải data scope (P6B-1).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataScopeServiceImplTest {

    @Mock private AuthorizationService authorizationService;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private RolePermissionScopeRepository rolePermissionScopeRepository;
    @Mock private CustomerPortfolioRepository customerPortfolioRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private DataScopeServiceImpl service;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        when(authorizationService.getRoleCodes(userId)).thenReturn(Set.of("SALES"));
        User user = User.builder().id(userId).username("sales01").name("Sales 01").build();
        when(userRepository.findByUsername("sales01")).thenReturn(Optional.of(user));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("sales01", "n/a",
                        List.of(new SimpleGrantedAuthority("PERM_CUSTOMER_VIEW"))));
    }

    @Test
    @DisplayName("TC-P6B-01: OWNER luôn có phạm vi toàn cửa hàng")
    void ownerAlwaysStoreWide() {
        when(authorizationService.getRoleCodes(userId)).thenReturn(Set.of("OWNER"));
        assertEquals(DataScope.STORE_ALL, service.scopeFor(userId, PermissionCode.CUSTOMER_VIEW));
    }

    @Test
    @DisplayName("TC-P6B-02: Người dùng không có vai trò hiệu lực mặc định toàn cửa hàng")
    void noActiveRoleDefaultsStoreWide() {
        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of());
        assertEquals(DataScope.STORE_ALL, service.scopeFor(userId, PermissionCode.CUSTOMER_VIEW));
    }

    @Test
    @DisplayName("TC-P6B-03: SALES đọc scope CUSTOMER_PORTFOLIO cho quyền khách hàng")
    void salesScopeIsPortfolio() {
        RoleDefinition salesRole = RoleDefinition.builder().id(UUID.randomUUID()).code("SALES").build();
        UserRole userRole = UserRole.builder().user(User.builder().id(userId).build())
                .role(salesRole).validFrom(LocalDateTime.now().minusDays(1)).build();
        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of(userRole));
        when(rolePermissionScopeRepository.findByRoleIdInAndPermissionCode(anyCollection(),
                eq(PermissionCode.CUSTOMER_VIEW)))
                .thenReturn(List.of(RolePermissionScope.builder()
                        .role(salesRole)
                        .permissionCode(PermissionCode.CUSTOMER_VIEW)
                        .dataScope(DataScope.CUSTOMER_PORTFOLIO)
                        .build()));

        assertEquals(DataScope.CUSTOMER_PORTFOLIO, service.scopeFor(userId, PermissionCode.CUSTOMER_VIEW));
        assertTrue(service.isPortfolioScoped(PermissionCode.CUSTOMER_VIEW));
        assertFalse(service.isStoreWide(PermissionCode.CUSTOMER_VIEW));
    }

    @Test
    @DisplayName("TC-P6B-04: Nhiều vai trò cùng quyền chọn scope rộng nhất")
    void multipleRolesPickBroadestScope() {
        RoleDefinition salesRole = RoleDefinition.builder().id(UUID.randomUUID()).code("SALES").build();
        RoleDefinition shipperRole = RoleDefinition.builder().id(UUID.randomUUID()).code("SHIPPER").build();
        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of(
                        UserRole.builder().role(salesRole).build(),
                        UserRole.builder().role(shipperRole).build()));
        when(rolePermissionScopeRepository.findByRoleIdInAndPermissionCode(anyCollection(),
                eq(PermissionCode.SALES_ORDER_VIEW)))
                .thenReturn(List.of(
                        RolePermissionScope.builder().role(shipperRole)
                                .permissionCode(PermissionCode.SALES_ORDER_VIEW)
                                .dataScope(DataScope.ASSIGNED_RECORDS).build(),
                        RolePermissionScope.builder().role(salesRole)
                                .permissionCode(PermissionCode.SALES_ORDER_VIEW)
                                .dataScope(DataScope.CUSTOMER_PORTFOLIO).build()));

        assertEquals(DataScope.CUSTOMER_PORTFOLIO, service.scopeFor(userId, PermissionCode.SALES_ORDER_VIEW));
    }

    @Test
    @DisplayName("TC-P6B-05: Khách ngoài portfolio bị chặn truy cập")
    void customerOutsidePortfolioIsBlocked() {
        UUID customerId = UUID.randomUUID();
        when(rolePermissionScopeRepository.findByRoleIdInAndPermissionCode(anyCollection(),
                eq(PermissionCode.CUSTOMER_VIEW)))
                .thenReturn(List.of(RolePermissionScope.builder()
                        .role(RoleDefinition.builder().id(UUID.randomUUID()).build())
                        .permissionCode(PermissionCode.CUSTOMER_VIEW)
                        .dataScope(DataScope.CUSTOMER_PORTFOLIO)
                        .build()));
        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of(UserRole.builder()
                        .role(RoleDefinition.builder().id(UUID.randomUUID()).code("SALES").build())
                        .build()));
        when(customerPortfolioRepository.existsActive(eq(customerId), eq(userId), any(LocalDateTime.class)))
                .thenReturn(false);

        assertFalse(service.canAccessCustomer(customerId, PermissionCode.CUSTOMER_VIEW));
    }

    @Test
    @DisplayName("TC-P6B-06: Shipper chỉ truy cập bản ghi được phân công cho mình")
    void shipperAssignedRecordsOnly() {
        when(authorizationService.getRoleCodes(userId)).thenReturn(Set.of("SHIPPER"));
        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of(UserRole.builder()
                        .role(RoleDefinition.builder().id(UUID.randomUUID()).code("SHIPPER").build())
                        .build()));
        when(rolePermissionScopeRepository.findByRoleIdInAndPermissionCode(anyCollection(),
                eq(PermissionCode.SALES_ORDER_VIEW)))
                .thenReturn(List.of(RolePermissionScope.builder()
                        .role(RoleDefinition.builder().id(UUID.randomUUID()).build())
                        .permissionCode(PermissionCode.SALES_ORDER_VIEW)
                        .dataScope(DataScope.ASSIGNED_RECORDS)
                        .build()));

        assertTrue(service.canAccessAssignedRecord(userId, PermissionCode.SALES_ORDER_VIEW));
        assertFalse(service.canAccessAssignedRecord(UUID.randomUUID(), PermissionCode.SALES_ORDER_VIEW));
    }

    @Test
    @DisplayName("TC-P6B-07: Tạo khách hàng tự gán vào portfolio của sales")
    void createCustomerBindsPortfolio() {
        UUID customerId = UUID.randomUUID();
        when(rolePermissionScopeRepository.findByRoleIdInAndPermissionCode(anyCollection(),
                eq(PermissionCode.CUSTOMER_VIEW)))
                .thenReturn(List.of(RolePermissionScope.builder()
                        .role(RoleDefinition.builder().id(UUID.randomUUID()).build())
                        .permissionCode(PermissionCode.CUSTOMER_VIEW)
                        .dataScope(DataScope.CUSTOMER_PORTFOLIO)
                        .build()));
        when(userRoleRepository.findActiveByUserId(eq(userId), any(LocalDateTime.class)))
                .thenReturn(List.of(UserRole.builder()
                        .role(RoleDefinition.builder().id(UUID.randomUUID()).code("SALES").build())
                        .build()));
        when(customerPortfolioRepository.existsActive(eq(customerId), eq(userId), any(LocalDateTime.class)))
                .thenReturn(false);
        User sales = User.builder().id(userId).username("sales01").build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(sales));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(
                Customer.builder().id(customerId).name("Khách mới").build()));

        service.bindCurrentUserToPortfolio(customerId);

        verify(customerPortfolioRepository).save(any(CustomerPortfolio.class));
    }
}
