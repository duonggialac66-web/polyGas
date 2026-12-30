package poly.duantn.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import poly.duantn.controller.ExpenseController;
import poly.duantn.controller.UserRoleUpdateController;
import poly.duantn.dto.CloseShiftRequest;
import poly.duantn.dto.ExpenseRequest;
import poly.duantn.dto.ExpenseResponse;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Expense;
import poly.duantn.entity.ExpenseCategory;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.*;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.ExpenseService;
import poly.duantn.service.PermissionBroadcastService;
import poly.duantn.service.RevenueSummaryService;
import poly.duantn.service.UserService;
import poly.duantn.service.impl.CashSettlementServiceImpl;
import poly.duantn.service.impl.DeliveryReportServiceImpl;
import poly.duantn.service.impl.ExpenseServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RbacSingleSourceAuthorizationTest {

    @Mock private UserRepository userRepository;
    @Mock private ExpenseService expenseService;
    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private poly.duantn.service.InventoryService inventoryService;

    @Mock private CashSettlementRepository cashSettlementRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private ExpenseCategoryRepository expenseCategoryRepository;
    @Mock private MonthlySalaryInputRepository monthlySalaryInputRepository;
    @Mock private RevenueSummaryService revenueSummaryService;

    @Mock private UserRoleRepository userRoleRepository;
    @Mock private RoleDefinitionRepository roleDefinitionRepository;
    @Mock private RolePermissionRepository rolePermissionRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private PermissionBroadcastService permissionBroadcastService;
    @Mock private UserService userService;

    @InjectMocks private ExpenseController expenseController;
    @InjectMocks private ExpenseServiceImpl expenseServiceImpl;
    @InjectMocks private DeliveryReportServiceImpl deliveryReportService;
    @InjectMocks private CashSettlementServiceImpl cashSettlementService;
    @InjectMocks private UserRoleUpdateController userRoleUpdateController;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private Authentication auth(String username, String... authorities) {
        return new UsernamePasswordAuthenticationToken(
                username, "n/a", Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList());
    }

    @Test
    @DisplayName("SHIPPER tạo/xem chi phí bị ép đúng user_id của chính mình, không xem được của người khác")
    void shipperExpenseIsStrictlyScopedToSelf() {
        UUID shipper1Id = UUID.randomUUID();
        UUID shipper2Id = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        User shipper1 = User.builder().id(shipper1Id).username("shipper01").name("Shipper 1").role(Role.EMPLOYEE).build();
        ExpenseCategory category = ExpenseCategory.builder().id(categoryId).name("Xăng xe").normalizedName("xang xe").build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper1));
        when(userRepository.existsById(shipper1Id)).thenReturn(true);
        when(authorizationService.getRoleCodes(shipper1Id)).thenReturn(Set.of("SHIPPER"));
        when(expenseCategoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(inv -> {
            Expense e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        when(expenseService.createExpense(any(ExpenseRequest.class), eq("shipper01")))
                .thenAnswer(inv -> expenseServiceImpl.createExpense(inv.getArgument(0), inv.getArgument(1)));
        when(expenseService.getExpenses(any(), any(), anyBoolean(), eq("shipper01")))
                .thenAnswer(inv -> expenseServiceImpl.getExpenses(
                        inv.getArgument(0), inv.getArgument(1), inv.getArgument(2), inv.getArgument(3)));

        Authentication shipperAuth = auth("shipper01", "ROLE_SHIPPER", PermissionCode.EXPENSE_MANAGE.authority());

        // Cố tình gửi employeeId của shipper2 khi tạo chi phí → backend bỏ qua, luôn gán shipper1Id
        ExpenseRequest req = new ExpenseRequest();
        req.setEmployeeId(shipper2Id);
        req.setCategoryId(categoryId);
        req.setAmount(50000.0);
        req.setDescription("Đổ xăng");

        var created = expenseController.createExpense(req, shipperAuth);
        assertEquals(shipper1Id, created.getBody().getData().getEmployeeId());

        // Cố tình xem chi phí của shipper2 → 403 AccessDeniedException
        assertThrows(AccessDeniedException.class,
                () -> expenseController.getDailyExpenses(shipper2Id, LocalDate.now(), false, shipperAuth));

        // Không truyền employeeId → vẫn chỉ lấy của shipper1Id
        LocalDate today = LocalDate.now();
        when(expenseRepository.findActiveByEmployeeIdAndExpenseDate(shipper1Id, today)).thenReturn(List.of());
        expenseController.getDailyExpenses(null, today, false, shipperAuth);
        verify(expenseRepository).findActiveByEmployeeIdAndExpenseDate(shipper1Id, today);
    }

    @Test
    @DisplayName("SHIPPER không xem được báo cáo giao gas của shipper khác")
    void shipperCannotViewOtherShipperDeliveryReports() {
        UUID shipper1Id = UUID.randomUUID();
        UUID shipper2Id = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();

        User shipper1 = User.builder().id(shipper1Id).username("shipper01").role(Role.EMPLOYEE).build();
        User shipper2 = User.builder().id(shipper2Id).username("shipper02").role(Role.EMPLOYEE).build();
        DeliveryReport reportOfShipper2 = DeliveryReport.builder().id(reportId).employee(shipper2).build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper1));
        when(deliveryReportRepository.findById(reportId)).thenReturn(Optional.of(reportOfShipper2));

        SecurityContextHolder.getContext().setAuthentication(
                auth("shipper01", "ROLE_SHIPPER", PermissionCode.DELIVERY_REPORT_VIEW.authority()));

        assertThrows(AccessDeniedException.class, () -> deliveryReportService.getReportById(reportId));
        assertThrows(AccessDeniedException.class, () -> deliveryReportService.getAllReportsFiltered(
                shipper2Id, LocalDate.now(), null, null));
    }

    @Test
    @DisplayName("SHIPPER không xem dữ liệu ca hoặc chốt ca hộ shipper khác")
    void shipperCannotCloseOrViewAnotherShipperShift() {
        UUID shipper1Id = UUID.randomUUID();
        UUID shipper2Id = UUID.randomUUID();
        User shipper1 = User.builder().id(shipper1Id).username("shipper01").role(Role.EMPLOYEE).build();
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper1));

        SecurityContextHolder.getContext().setAuthentication(
                auth("shipper01", "ROLE_SHIPPER",
                        PermissionCode.COD_VIEW.authority(), PermissionCode.COD_SHIFT_CLOSE.authority()));

        assertThrows(AccessDeniedException.class,
                () -> cashSettlementService.getShiftData(shipper2Id, LocalDate.now()));

        CloseShiftRequest req = new CloseShiftRequest();
        req.setEmployeeId(shipper2Id);
        req.setSubmittedAmount(BigDecimal.valueOf(100000));
        assertThrows(AccessDeniedException.class,
                () -> cashSettlementService.closeShift(req, "shipper01"));
    }

    @Test
    @DisplayName("PUT /users/{id}/roles chặn non-OWNER cấp/thu OWNER (403), chặn >1 OWNER (400) và chặn gán CUSTOMER")
    void updateUserRolesEnforcesOwnerAndCustomerGuards() {
        UUID existingOwnerId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UUID ownerRoleId = UUID.randomUUID();
        UUID customerRoleId = UUID.randomUUID();
        UUID cskhRoleId = UUID.randomUUID();

        User targetStaff = User.builder().id(targetId).username("cskh01").role(Role.EMPLOYEE).build();
        when(userRepository.findById(targetId)).thenReturn(Optional.of(targetStaff));
        when(userRoleRepository.findActiveByUserId(eq(targetId), any())).thenReturn(List.of());
        RoleDefinition ownerRole = RoleDefinition.builder().id(ownerRoleId).code("OWNER").build();
        when(roleDefinitionRepository.findById(ownerRoleId)).thenReturn(Optional.of(ownerRole));
        when(roleDefinitionRepository.findById(customerRoleId)).thenReturn(
                Optional.of(RoleDefinition.builder().id(customerRoleId).code("CUSTOMER").build()));
        when(roleDefinitionRepository.findById(cskhRoleId)).thenReturn(
                Optional.of(RoleDefinition.builder().id(cskhRoleId).code("CSKH").build()));

        Authentication nonOwnerAdmin = auth("admin2", "ROLE_ADMIN", PermissionCode.ROLE_ASSIGN.authority());

        // 1. ADMIN cố gán OWNER -> 403 AccessDeniedException
        assertThrows(AccessDeniedException.class, () -> userRoleUpdateController.updateUserRoles(
                targetId, Map.of("roleIds", List.of(ownerRoleId.toString())), nonOwnerAdmin));

        // 2. OWNER cố gán OWNER thứ 2 khi đã tồn tại 1 OWNER active -> 400 BadRequestException
        when(userRoleRepository.findActiveUserIdsByRoleCode(eq("OWNER"), any()))
                .thenReturn(List.of(existingOwnerId));
        Authentication ownerAuth = auth("admin", "ROLE_OWNER", PermissionCode.ROLE_ASSIGN.authority());
        BadRequestException secondOwnerEx = assertThrows(BadRequestException.class,
                () -> userRoleUpdateController.updateUserRoles(
                        targetId, Map.of("roleIds", List.of(ownerRoleId.toString())), ownerAuth));
        assertTrue(secondOwnerEx.getMessage().contains("duy nhất 1"));

        // 3. OWNER cố thu hồi OWNER cuối cùng của chính tài khoản OWNER -> 400 BadRequestException
        User soleOwner = User.builder().id(existingOwnerId).username("admin").role(Role.ADMIN).build();
        poly.duantn.entity.UserRole activeOwnerLink = poly.duantn.entity.UserRole.builder()
                .user(soleOwner).role(ownerRole).build();
        when(userRepository.findById(existingOwnerId)).thenReturn(Optional.of(soleOwner));
        when(userRoleRepository.findActiveByUserId(eq(existingOwnerId), any())).thenReturn(List.of(activeOwnerLink));
        when(userRoleRepository.countActiveByRoleId(ownerRoleId)).thenReturn(1L);

        assertThrows(AccessDeniedException.class, () -> userRoleUpdateController.updateUserRoles(
                existingOwnerId, Map.of("roleIds", List.of(cskhRoleId.toString())), nonOwnerAdmin));
        assertThrows(BadRequestException.class, () -> userRoleUpdateController.updateUserRoles(
                existingOwnerId, Map.of("roleIds", List.of(cskhRoleId.toString())), ownerAuth));

        // 4. OWNER vẫn bị chặn gán CUSTOMER cho nhân sự
        assertThrows(BadRequestException.class, () -> userRoleUpdateController.updateUserRoles(
                targetId, Map.of("roleIds", List.of(customerRoleId.toString())), ownerAuth));
    }
}
