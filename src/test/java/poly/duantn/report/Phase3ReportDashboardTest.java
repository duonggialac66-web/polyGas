package poly.duantn.report;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import poly.duantn.controller.DeliveryReportController;
import poly.duantn.dto.*;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.repository.*;
import poly.duantn.service.DeliveryReportService;
import poly.duantn.service.impl.DashboardServiceImpl;
import poly.duantn.service.impl.ReportServiceImpl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit test cho toàn bộ các nghiệp vụ Phase 3 (T3.1 -> T3.6)
 */
@ExtendWith(MockitoExtension.class)
public class Phase3ReportDashboardTest {

    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private DeliveryReportService deliveryReportService;
    @Mock private JdbcTemplate jdbcTemplate;

    @InjectMocks private ReportServiceImpl reportService;
    @InjectMocks private DashboardServiceImpl dashboardService;
    @InjectMocks private DeliveryReportController deliveryReportController;

    @Test
    @DisplayName("T3.1: Lợi nhuận gộp dùng fallback giá nhập NCC và cảnh báo khi thiếu giá vốn (không gán lãi = 0)")
    void testGrossProfitFallbackAndMissingCostWarning() {
        Inventory inv12 = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 12kg Xám").fullQuantity(50).warningThreshold(10).build();
        Inventory invMini = Inventory.builder().id(UUID.randomUUID()).containerType("Gas Lon Mini").fullQuantity(100).warningThreshold(20).build();

        LocalDate today = LocalDate.now();
        DeliveryReport r1 = DeliveryReport.builder().id(UUID.randomUUID()).inventory(inv12).quantity(10).total(3_800_000.0).reportDate(today).build();
        DeliveryReport r2 = DeliveryReport.builder().id(UUID.randomUUID()).inventory(invMini).quantity(5).total(125_000.0).reportDate(today).build();

        PurchaseOrder po = PurchaseOrder.builder()
                .id(UUID.randomUUID())
                .orderCode("PO-001")
                .status(PurchaseOrderStatus.RECEIVED)
                .orderDate(today.minusDays(3))
                .items(List.of(
                        PurchaseOrderItem.builder().inventory(inv12).quantity(20).unitPrice(280_000.0).build()
                ))
                .build();

        when(deliveryReportRepository.findByReportDateBetweenWithDetails(today.withDayOfMonth(1), today))
                .thenReturn(List.of(r1, r2));
        when(purchaseOrderRepository.findByStatusWithDetailsOrderByOrderDateDesc(PurchaseOrderStatus.RECEIVED))
                .thenReturn(List.of(po));

        GrossProfitResponse res = reportService.getGrossProfit(today.withDayOfMonth(1), today);

        assertEquals(3_925_000.0, res.getTotalRevenue());
        assertEquals(15, res.getTotalQuantity());
        assertEquals(1, res.getFallbackCostProductsCount());
        assertEquals(1, res.getMissingCostProductsCount());
        assertNotNull(res.getWarningMessage());
        assertEquals(2, res.getItems().size());

        GrossProfitResponse.GrossProfitItemDto item12 = res.getItems().get(0);
        assertEquals("Bình 12kg Xám", item12.getContainerType());
        assertFalse(item12.getMissingCost());
        assertEquals(1_000_000.0, item12.getGrossProfit());

        GrossProfitResponse.GrossProfitItemDto itemMini = res.getItems().get(1);
        assertEquals("Gas Lon Mini", itemMini.getContainerType());
        assertTrue(itemMini.getMissingCost());
        assertNull(itemMini.getGrossProfit(), "Không được gán lãi = 0 khi thiếu giá vốn");
    }

    @Test
    @DisplayName("T3.2: Biểu đồ xuất/nhập kho trả đủ 12 tháng liên tiếp, tháng trống vẫn có giá trị 0")
    void testStockMovementReturns12MonthsWithZeroFill() {
        Inventory inv12 = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 12kg Xám").build();
        LocalDate today = LocalDate.now();

        PurchaseOrder po = PurchaseOrder.builder()
                .id(UUID.randomUUID())
                .orderCode("PO-002")
                .status(PurchaseOrderStatus.RECEIVED)
                .orderDate(today)
                .items(List.of(
                        PurchaseOrderItem.builder().inventory(inv12).quantity(30).emptyExchangedQty(20).build()
                ))
                .build();

        DeliveryReport del = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .inventory(inv12)
                .quantity(12)
                .emptyReturnedQty(10)
                .reportDate(today)
                .build();

        when(jdbcTemplate.queryForList(anyString(), any(Object[].class))).thenReturn(Collections.emptyList());
        when(purchaseOrderRepository.findByStatusWithDetailsOrderByOrderDateDesc(PurchaseOrderStatus.RECEIVED))
                .thenReturn(List.of(po));
        when(deliveryReportRepository.findByReportDateBetweenWithDetails(any(), any()))
                .thenReturn(List.of(del));

        StockMovementResponse res = reportService.getStockMovement(null, 12);

        assertEquals(12, res.getSeries().size());
        assertEquals("DERIVED_FROM_ORDERS", res.getDataSource());
        assertEquals(0, res.getSeries().get(0).getInboundFull());

        StockMovementResponse.StockMovementMonthDto currentBucket = res.getSeries().get(11);
        assertEquals(30, currentBucket.getInboundFull());
        assertEquals(12, currentBucket.getOutboundFull());
        assertEquals(10, currentBucket.getInboundEmpty());
        assertEquals(20, currentBucket.getOutboundEmpty());
    }

    @Test
    @DisplayName("T3.3: Cảnh báo vỏ nợ NCC và Khách hàng tính đúng số ngày để lâu từ giao dịch gần nhất")
    void testCylinderDebtsCalculatesDaysOutstanding() {
        LocalDate today = LocalDate.now();
        Supplier sup = Supplier.builder().id(UUID.randomUUID()).name("Petrolimex").phone("0901").owedEmptyQty(12).build();
        PurchaseOrder po = PurchaseOrder.builder().id(UUID.randomUUID()).orderCode("PO-99").status(PurchaseOrderStatus.RECEIVED).orderDate(today.minusDays(5)).build();

        Customer cus = Customer.builder().id(UUID.randomUUID()).name("Quán Cô Ba").phone("0902").customerTier("SI").owedEmptyQty(4).build();
        DeliveryReport del = DeliveryReport.builder().id(UUID.randomUUID()).reportDate(today.minusDays(3)).createdAt(LocalDateTime.now().minusDays(3)).build();

        when(supplierRepository.findByOwedEmptyQtyGreaterThanOrderByOwedEmptyQtyDesc(0)).thenReturn(List.of(sup));
        when(purchaseOrderRepository.findBySupplierIdOrderByOrderDateDesc(sup.getId())).thenReturn(List.of(po));
        when(customerRepository.findByOwedEmptyQtyGreaterThanOrderByOwedEmptyQtyDesc(0)).thenReturn(List.of(cus));
        when(deliveryReportRepository.findByCustomerIdWithDetails(cus.getId())).thenReturn(List.of(del));

        CylinderDebtAlertResponse res = reportService.getCylinderDebts();

        assertEquals(1, res.getTotalSupplierDebtsCount());
        assertEquals(12, res.getTotalSupplierOwedEmpty());
        assertEquals(5L, res.getSupplierDebts().get(0).getDaysOutstanding());

        assertEquals(1, res.getTotalCustomerDebtsCount());
        assertEquals(4, res.getTotalCustomerOwedEmpty());
        assertEquals(3L, res.getCustomerDebts().get(0).getDaysOutstanding());
    }

    @Test
    @DisplayName("T3.4: Báo cáo theo nhân viên phân quyền đúng (Employee chỉ thấy của mình, Admin thấy tất cả)")
    void testEmployeePerformanceRoleIsolation() {
        User u1 = User.builder().id(UUID.randomUUID()).username("shipper01").name("Giao").role(Role.EMPLOYEE).build();
        User u2 = User.builder().id(UUID.randomUUID()).username("shipper02").name("Tốc").role(Role.EMPLOYEE).build();

        DeliveryReport d1 = DeliveryReport.builder().employee(u1).quantity(4).total(1_400_000.0).actualReceived(1_400_000.0).paymentStatus(PaymentStatus.PAID).build();
        DeliveryReport d2 = DeliveryReport.builder().employee(u2).quantity(2).total(700_000.0).actualReceived(0.0).paymentStatus(PaymentStatus.DEBT).build();

        when(deliveryReportRepository.findByReportDateBetweenWithDetails(any(), any())).thenReturn(List.of(d1, d2));

        EmployeePerformanceResponse empView = reportService.getEmployeePerformance("2026-12", "shipper01", false);
        assertEquals(1, empView.getEmployees().size());
        assertEquals("shipper01", empView.getEmployees().get(0).getUsername());
        assertFalse(empView.getCommissionAvailable());
        assertNull(empView.getEmployees().get(0).getCommissionEarned());

        EmployeePerformanceResponse adminView = reportService.getEmployeePerformance("2026-12", "admin", true);
        assertEquals(2, adminView.getEmployees().size());
        assertEquals(2_100_000.0, adminView.getTotalRevenue());
    }

    @Test
    @DisplayName("T3.5: Dashboard summary khớp dữ liệu thô cùng kỳ và lọc đúng bình sắp hết theo warningThreshold")
    void testDashboardSummaryMatchesRawData() {
        LocalDate today = LocalDate.now();
        UUID linkedOrderId = UUID.randomUUID();

        DeliveryReport rToday = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .customerOrderId(linkedOrderId)
                .quantity(3)
                .total(1_050_000.0)
                .actualReceived(500_000.0)
                .paymentStatus(PaymentStatus.DEBT)
                .reportDate(today)
                .build();

        CustomerOrderEntity linkedOrder = CustomerOrderEntity.builder()
                .id(linkedOrderId)
                .totalAmount(1_050_000.0)
                .status(CustomerOrderStatus.COMPLETED)
                .createdAt(today.atTime(9, 0))
                .build();
        CustomerOrderEntity extraOrder = CustomerOrderEntity.builder()
                .id(UUID.randomUUID())
                .totalAmount(380_000.0)
                .status(CustomerOrderStatus.COMPLETED)
                .createdAt(today.atTime(10, 0))
                .build();

        Inventory lowInv = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 45kg").fullQuantity(5).emptyQuantity(2).warningThreshold(5).build();
        Inventory okInv = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 12kg").fullQuantity(40).emptyQuantity(10).warningThreshold(15).build();

        when(deliveryReportRepository.findByReportDateBetweenWithDetails(today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth())))
                .thenReturn(List.of(rToday));
        when(customerOrderRepository.findByStatusWithDetails(CustomerOrderStatus.COMPLETED))
                .thenReturn(List.of(linkedOrder, extraOrder));
        when(deliveryReportRepository.findAllByReportDateWithDetails(today)).thenReturn(List.of(rToday));
        when(expenseRepository.findByExpenseDateBetween(today, today)).thenReturn(List.of(
                Expense.builder().amount(50_000.0).expenseDate(today).build()
        ));
        when(customerOrderRepository.countByCreatedAtBetween(any(), any())).thenReturn(2L);
        when(deliveryReportRepository.findByPaymentStatusWithDetails(PaymentStatus.DEBT)).thenReturn(List.of(rToday));
        when(inventoryRepository.findAll()).thenReturn(List.of(lowInv, okInv));

        DashboardSummaryResponse res = dashboardService.getSummary(today);

        assertEquals(1_430_000.0, res.getMonthlyRevenue()); // 1,050,000 + 380,000 (không tính trùng linkedOrder)
        assertEquals(2L, res.getTodayOrdersCount());
        assertEquals(1L, res.getTodayDeliveriesCount());
        assertEquals(550_000.0, res.getUncollectedDebtAmount());
        assertEquals(1, res.getLowStockCount());
        assertEquals("Bình 45kg", res.getLowStockItems().get(0).getContainerType());
    }

    @Test
    @DisplayName("T3.6: DeliveryReportController hỗ trợ lọc trực tiếp theo customerId")
    void testDeliveryReportControllerFiltersByCustomerId() {
        UUID customerId = UUID.randomUUID();
        Customer cus = Customer.builder().id(customerId).name("Đại Lý Gas Hoàng Gia").owedEmptyQty(2).build();
        Inventory inv = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 12kg Xám").build();
        User emp = User.builder().id(UUID.randomUUID()).name("Shipper 01").build();
        DeliveryReport report = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .customer(cus)
                .customerName(cus.getName())
                .inventory(inv)
                .employee(emp)
                .quantity(2)
                .emptyReturnedQty(2)
                .unitPrice(380_000.0)
                .total(760_000.0)
                .actualReceived(760_000.0)
                .paymentStatus(PaymentStatus.PAID)
                .reportDate(LocalDate.now())
                .build();

        when(deliveryReportRepository.findByCustomerIdWithDetails(customerId)).thenReturn(List.of(report));

        ResponseEntity<ApiResponse<List<DeliveryReportResponse>>> resp =
                deliveryReportController.getAllReports(null, customerId, null, null, null, null);

        assertTrue(resp.getBody().isSuccess());
        assertEquals(1, resp.getBody().getData().size());
        assertEquals("Đại Lý Gas Hoàng Gia", resp.getBody().getData().get(0).getCustomerName());
        verify(deliveryReportRepository, times(1)).findByCustomerIdWithDetails(customerId);
    }
}
