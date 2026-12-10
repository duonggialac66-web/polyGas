package poly.duantn.salary;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.*;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.*;
import poly.duantn.service.DocumentChangeLogService;
import poly.duantn.service.impl.SalaryServiceImpl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SalaryServiceTest {

    @Mock private SalaryConfigRepository salaryConfigRepository;
    @Mock private SalaryFormulaRepository salaryFormulaRepository;
    @Mock private MonthlySalaryInputRepository monthlySalaryInputRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private UserRepository userRepository;
    @Mock private DocumentChangeLogService documentChangeLogService;

    @InjectMocks private SalaryServiceImpl salaryService;

    private static final String DEFAULT_EXPR =
            "(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus";

    @Test
    @DisplayName("TC-SAL-01: Tính lương SpEL chuẩn với 26 ngày công, 100 bình 12kg, hệ số 1.2")
    void testCalculatePayrollWith26Days100CylindersAnd1Point2Overtime() {
        UUID shipperId = UUID.randomUUID();
        UUID inv12Id = UUID.randomUUID();
        UUID formulaId = UUID.randomUUID();

        User shipper = User.builder()
                .id(shipperId)
                .name("Nguyễn Văn Giao")
                .username("shipper01")
                .role(Role.EMPLOYEE)
                .status(UserStatus.ACTIVE)
                .baseSalary(7_000_000.0)
                .build();

        User customer = User.builder()
                .id(UUID.randomUUID())
                .name("Khách Hàng")
                .username("customer01")
                .role(Role.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .baseSalary(0.0)
                .build();

        Inventory inv12 = Inventory.builder()
                .id(inv12Id)
                .containerType("Bình 12kg Xám")
                .build();

        SalaryConfig cfg12 = SalaryConfig.builder()
                .id(UUID.randomUUID())
                .inventory(inv12)
                .commissionPerUnit(15_000.0)
                .milestoneBonusThreshold(100)
                .milestoneBonusAmount(500_000.0)
                .build();

        SalaryFormula formula = SalaryFormula.builder()
                .id(formulaId)
                .name("Công thức chuẩn")
                .formulaExpression(DEFAULT_EXPR)
                .isActive(true)
                .effectiveDate(LocalDate.of(2026, 1, 1))
                .build();

        MonthlySalaryInput input = MonthlySalaryInput.builder()
                .id(UUID.randomUUID())
                .employee(shipper)
                .month("2026-11")
                .workDays(26.0)
                .overtime(1.2)
                .bonus(0.0)
                .isFinalized(false)
                .build();

        // Đơn đặt gas đã giao thành công trong tháng: 100 bình 12kg
        CustomerOrderEntity completedOrder = CustomerOrderEntity.builder()
                .id(UUID.randomUUID())
                .assignedEmployee(shipper)
                .status(CustomerOrderStatus.COMPLETED)
                .build();
        completedOrder.addItem(CustomerOrderItemEntity.builder()
                .inventory(inv12)
                .quantity(100)
                .unitPrice(380_000.0)
                .build());

        when(monthlySalaryInputRepository.existsByMonthAndIsFinalizedTrue("2026-11")).thenReturn(false);
        when(monthlySalaryInputRepository.findByMonth("2026-11")).thenReturn(List.of(input));
        when(salaryFormulaRepository.findFirstByIsActiveTrueOrderByEffectiveDateDesc()).thenReturn(Optional.of(formula));
        when(userRepository.findAll()).thenReturn(List.of(shipper, customer));
        when(customerOrderRepository.findByStatusAndUpdatedAtBetween(eq(CustomerOrderStatus.COMPLETED), any(), any()))
                .thenReturn(List.of(completedOrder));
        when(salaryConfigRepository.findAllByOrderByInventoryContainerTypeAsc()).thenReturn(List.of(cfg12));
        when(monthlySalaryInputRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        SalaryMonthlyPayrollResponse payroll = salaryService.calculateMonthlyPayroll("2026-11", null);

        assertEquals("2026-11", payroll.getMonth());
        assertFalse(payroll.getIsFinalized());
        // CUSTOMER bị loại khỏi bảng lương
        assertEquals(1, payroll.getEmployeeCount());

        SalaryBreakdownResponse row = payroll.getEmployees().get(0);
        // 100 * 15,000 + 500,000 mốc = 2,000,000 hoa hồng
        assertEquals(2_000_000.0, row.getCommissionTotal());
        // (7,000,000 / 26 * 26) + (2,000,000 * 1.2) + 0 = 9,400,000
        assertEquals(9_400_000.0, row.getCalculatedSalary());
        assertEquals(100, row.getTotalCylindersDelivered());
        assertTrue(row.getCommissionDetails().get(0).getMilestoneAchieved());
    }

    @Test
    @DisplayName("TC-SAL-02: Công thức SpEL sai cú pháp, sai biến hoặc bảo mật trả lỗi rõ ràng")
    void testInvalidSpelFormulaThrowsClearBadRequest() {
        BadRequestException syntaxErr = assertThrows(BadRequestException.class,
                () -> salaryService.validateFormulaExpression("#baseSalary + * 2"));
        assertTrue(syntaxErr.getMessage().contains("không hợp lệ"));

        BadRequestException unknownVar = assertThrows(BadRequestException.class,
                () -> salaryService.validateFormulaExpression("#baseSalary + #secretVar"));
        assertTrue(unknownVar.getMessage().contains("#secretVar"));

        BadRequestException injection = assertThrows(BadRequestException.class,
                () -> salaryService.validateFormulaExpression("T(java.lang.Runtime).getRuntime()"));
        assertTrue(injection.getMessage().contains("không được phép"));

        BadRequestException divZero = assertThrows(BadRequestException.class,
                () -> salaryService.evaluateFormula("#baseSalary / 0", 7_000_000, 26, 0, 1, 0));
        assertTrue(divZero.getMessage().contains("chia cho 0"));
    }

    @Test
    @DisplayName("TC-SAL-03: Tính lương cùng lúc cho nhiều nhân viên (3 nhân sự)")
    void testCalculatePayrollForMultipleEmployees() {
        User admin = User.builder().id(UUID.randomUUID()).name("Admin").username("admin")
                .role(Role.ADMIN).status(UserStatus.ACTIVE).baseSalary(15_000_000.0).build();
        User s1 = User.builder().id(UUID.randomUUID()).name("Shipper 1").username("shipper01")
                .role(Role.EMPLOYEE).status(UserStatus.ACTIVE).baseSalary(7_000_000.0).build();
        User s2 = User.builder().id(UUID.randomUUID()).name("Shipper 2").username("shipper02")
                .role(Role.EMPLOYEE).status(UserStatus.ACTIVE).baseSalary(6_800_000.0).build();

        SalaryFormula formula = SalaryFormula.builder()
                .id(UUID.randomUUID()).name("Chuẩn").formulaExpression(DEFAULT_EXPR).isActive(true).build();

        when(monthlySalaryInputRepository.existsByMonthAndIsFinalizedTrue("2026-11")).thenReturn(false);
        when(monthlySalaryInputRepository.findByMonth("2026-11")).thenReturn(Collections.emptyList());
        when(salaryFormulaRepository.findFirstByIsActiveTrueOrderByEffectiveDateDesc()).thenReturn(Optional.of(formula));
        when(userRepository.findAll()).thenReturn(List.of(admin, s1, s2));
        when(customerOrderRepository.findByStatusAndUpdatedAtBetween(eq(CustomerOrderStatus.COMPLETED), any(), any()))
                .thenReturn(Collections.emptyList());
        when(salaryConfigRepository.findAllByOrderByInventoryContainerTypeAsc()).thenReturn(Collections.emptyList());
        when(monthlySalaryInputRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        SalaryMonthlyPayrollResponse payroll = salaryService.calculateMonthlyPayroll("2026-11", null);

        assertEquals(3, payroll.getEmployeeCount());
        assertEquals(28_800_000.0, payroll.getTotalPayroll());
    }

    @Test
    @DisplayName("TC-SAL-04: Chốt kỳ lương khóa tháng — gọi finalize/calculate/input lại đều bị chặn")
    void testFinalizeLocksMonthAndBlocksRecalculation() {
        User emp = User.builder().id(UUID.randomUUID()).name("Giao").username("shipper01")
                .role(Role.EMPLOYEE).status(UserStatus.ACTIVE).baseSalary(7_000_000.0).build();
        SalaryFormula formula = SalaryFormula.builder()
                .id(UUID.randomUUID()).name("Chuẩn").formulaExpression(DEFAULT_EXPR).isActive(true).build();

        when(monthlySalaryInputRepository.existsByMonthAndIsFinalizedTrue("2026-11")).thenReturn(false);
        when(monthlySalaryInputRepository.findByMonth("2026-11")).thenReturn(Collections.emptyList());
        when(salaryFormulaRepository.findFirstByIsActiveTrueOrderByEffectiveDateDesc()).thenReturn(Optional.of(formula));
        when(userRepository.findAll()).thenReturn(List.of(emp));
        when(customerOrderRepository.findByStatusAndUpdatedAtBetween(eq(CustomerOrderStatus.COMPLETED), any(), any()))
                .thenReturn(Collections.emptyList());
        when(salaryConfigRepository.findAllByOrderByInventoryContainerTypeAsc()).thenReturn(Collections.emptyList());
        when(monthlySalaryInputRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        SalaryMonthlyPayrollResponse finalized = salaryService.finalizeMonthlyPayroll("2026-11", null, "admin");
        assertTrue(finalized.getIsFinalized());
        assertEquals("admin", finalized.getFinalizedBy());

        // Mô phỏng trạng thái đã chốt trong DB cho lần gọi tiếp theo
        when(monthlySalaryInputRepository.existsByMonthAndIsFinalizedTrue("2026-11")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> salaryService.finalizeMonthlyPayroll("2026-11", null, "admin"));
        assertThrows(BadRequestException.class, () -> salaryService.calculateMonthlyPayroll("2026-11", null));
        assertThrows(BadRequestException.class, () -> salaryService.saveMonthlyInput(
                SalaryInputRequest.builder().employeeId(emp.getId()).month("2026-11")
                        .workDays(24.0).overtime(1.0).bonus(0.0).build()));
    }

    @Test
    @DisplayName("TC-SAL-05: Hoa hồng cá nhân hiển thị Tạm tính khi chưa chốt và Đã chốt sau khi khóa kỳ")
    void testGetMyCommissionTemporaryAndFinalized() {
        UUID empId = UUID.randomUUID();
        UUID invId = UUID.randomUUID();
        User shipper = User.builder().id(empId).name("Giao").username("shipper01")
                .role(Role.EMPLOYEE).status(UserStatus.ACTIVE).baseSalary(7_000_000.0).build();
        Inventory inv12 = Inventory.builder().id(invId).containerType("Bình 12kg Xám").build();
        SalaryConfig cfg = SalaryConfig.builder().inventory(inv12).commissionPerUnit(15_000.0).build();
        SalaryFormula formula = SalaryFormula.builder().name("Chuẩn").formulaExpression(DEFAULT_EXPR).isActive(true).build();
        CustomerOrderEntity r1 = CustomerOrderEntity.builder()
                .assignedEmployee(shipper)
                .status(CustomerOrderStatus.COMPLETED)
                .build();
        r1.addItem(CustomerOrderItemEntity.builder().inventory(inv12).quantity(10).unitPrice(380_000.0).build());

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(customerOrderRepository.findByAssignedEmployeeIdAndStatusAndUpdatedAtBetween(
                eq(empId), eq(CustomerOrderStatus.COMPLETED), any(), any()))
                .thenReturn(List.of(r1));
        when(salaryConfigRepository.findAllByOrderByInventoryContainerTypeAsc()).thenReturn(List.of(cfg));
        when(monthlySalaryInputRepository.findByEmployeeIdAndMonth(empId, "2026-12")).thenReturn(Optional.empty());
        when(salaryFormulaRepository.findFirstByIsActiveTrueOrderByEffectiveDateDesc()).thenReturn(Optional.of(formula));

        SalaryMyCommissionResponse temp = salaryService.getMyCommission("2026-12", "shipper01");
        assertFalse(temp.getIsFinalized());
        assertEquals("Tạm tính", temp.getStatusLabel());
        assertEquals(10, temp.getTotalCylinders());
        assertEquals(150_000.0, temp.getCommissionTotal());
        assertEquals(7_150_000.0, temp.getEstimatedSalary());

        MonthlySalaryInput finalizedInput = MonthlySalaryInput.builder()
                .employee(shipper).month("2026-12").workDays(26.0).overtime(1.0).bonus(500_000.0)
                .commissionTotal(150_000.0).calculatedSalary(7_650_000.0)
                .isFinalized(true).finalizedAt(LocalDateTime.now()).salaryFormula(formula).build();
        when(monthlySalaryInputRepository.findByEmployeeIdAndMonth(empId, "2026-12")).thenReturn(Optional.of(finalizedInput));

        SalaryMyCommissionResponse locked = salaryService.getMyCommission("2026-12", "shipper01");
        assertTrue(locked.getIsFinalized());
        assertEquals("Đã chốt", locked.getStatusLabel());
        assertEquals(7_650_000.0, locked.getEstimatedSalary());
    }

    @Test
    @DisplayName("TC-SAL-06: Lưu công thức mới kích hoạt đúng và tắt công thức cũ")
    void testSaveFormulaDeactivatesOldActiveFormula() {
        SalaryFormula oldFormula = SalaryFormula.builder()
                .id(UUID.randomUUID()).name("Cũ").formulaExpression(DEFAULT_EXPR).isActive(true).build();

        when(salaryFormulaRepository.findAll()).thenReturn(List.of(oldFormula));
        when(salaryFormulaRepository.save(any(SalaryFormula.class))).thenAnswer(inv -> {
            SalaryFormula f = inv.getArgument(0);
            if (f.getId() == null) f.setId(UUID.randomUUID());
            return f;
        });

        SalaryFormulaRequest req = SalaryFormulaRequest.builder()
                .name("Công thức 2027")
                .formulaExpression("(#baseSalary / 24 * #workDays) + (#commissionTotal * #overtime) + #bonus")
                .isActive(true)
                .build();

        SalaryFormulaResponse saved = salaryService.saveFormula(req);

        assertFalse(oldFormula.getIsActive());
        assertTrue(saved.getIsActive());
        assertEquals("Công thức 2027", saved.getName());
    }
}
