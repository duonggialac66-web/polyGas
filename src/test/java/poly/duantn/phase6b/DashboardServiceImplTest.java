package poly.duantn.phase6b;

import org.junit.jupiter.api.AfterEach;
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
import poly.duantn.entity.*;
import poly.duantn.entity.enums.*;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.*;
import poly.duantn.service.impl.DashboardServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardServiceImplTest {

    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private ApprovalRequestRepository approvalRequestRepository;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private SupplierInvoiceRepository supplierInvoiceRepository;
    @Mock private PurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks private DashboardServiceImpl service;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateWith(String... authorities) {
        List<SimpleGrantedAuthority> granted = java.util.Arrays.stream(authorities)
                .map(SimpleGrantedAuthority::new)
                .toList();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user", "n/a", granted));
    }

    @Test
    @DisplayName("DB rỗng → tất cả chỉ số summary & financial trả 0 (không fallback mock)")
    void emptyDatabaseReturnsZeros() {
        authenticateWith("PERM_COST_VIEW", "PERM_PROFIT_VIEW");
        LocalDate today = LocalDate.of(2026, 12, 23);

        Map<String, Object> summary = service.getSummary(today, today);
        assertEquals(0, summary.get("totalOrders"));
        assertEquals(new BigDecimal("0.00"), summary.get("totalRevenue"));
        assertEquals(0, summary.get("activeCustomers"));
        assertEquals(0, summary.get("lowStockItems"));
        assertEquals(0, summary.get("pendingApprovals"));
        assertEquals(0, summary.get("deliveryBillsCount"));
        assertEquals(0, summary.get("deliveredQuantity"));
        assertEquals(new BigDecimal("0.00"), summary.get("actualCollectedAmount"));

        @SuppressWarnings("unchecked")
        Map<String, Object> finSummary = (Map<String, Object>) summary.get("financial");
        assertEquals(new BigDecimal("0.00"), finSummary.get("totalCost"));
        assertEquals(new BigDecimal("0.00"), finSummary.get("grossProfit"));
        assertEquals(false, finSummary.get("maskedCost"));
        assertEquals(false, finSummary.get("maskedProfit"));

        Map<String, Object> financial = service.getFinancial(today, today);
        assertEquals(new BigDecimal("0.00"), financial.get("revenue"));
        assertEquals(new BigDecimal("0.00"), financial.get("cogs"));
        assertEquals(new BigDecimal("0.00"), financial.get("operatingExpense"));
        assertEquals(new BigDecimal("0.00"), financial.get("netProfit"));
        assertEquals(new BigDecimal("0.00"), financial.get("cashBalance"));
        assertEquals(new BigDecimal("0.00"), financial.get("accountsReceivable"));
        assertEquals(new BigDecimal("0.00"), financial.get("accountsPayable"));
    }

    @Test
    @DisplayName("Tính đúng số liệu thật theo khoảng ngày, chống trùng đơn và tính quỹ tiền/công nợ")
    void calculatesRealMetricsWithDateFilterAndNoDoubleCount() {
        authenticateWith("PERM_COST_VIEW", "PERM_PROFIT_VIEW");
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 23);

        UUID orderInRangeId = UUID.randomUUID();
        Inventory gas12 = Inventory.builder()
                .id(UUID.randomUUID())
                .containerType("Bình 12kg Xám")
                .costPrice(250000.0)
                .fullQuantity(10)
                .warningThreshold(15)
                .build();
        Inventory gas45 = Inventory.builder()
                .id(UUID.randomUUID())
                .containerType("Bình 45kg")
                .costPrice(0.0) // chưa nhập giá vốn -> lấy fallback từ PO RECEIVED
                .fullQuantity(20)
                .warningThreshold(5)
                .build();

        // Đơn trong kỳ (COMPLETED) đã có DeliveryReport; đơn CANCELLED bị loại; đơn ngoài kỳ bị loại
        CustomerOrderEntity order1 = CustomerOrderEntity.builder()
                .id(orderInRangeId)
                .status(CustomerOrderStatus.COMPLETED)
                .totalAmount(760000.0)
                .createdAt(LocalDateTime.of(2026, 12, 10, 9, 0))
                .updatedAt(LocalDateTime.of(2026, 12, 10, 10, 0))
                .build();
        CustomerOrderEntity orderCancelled = CustomerOrderEntity.builder()
                .id(UUID.randomUUID())
                .status(CustomerOrderStatus.CANCELLED)
                .totalAmount(500000.0)
                .createdAt(LocalDateTime.of(2026, 12, 11, 9, 0))
                .build();
        CustomerOrderEntity orderOld = CustomerOrderEntity.builder()
                .id(UUID.randomUUID())
                .status(CustomerOrderStatus.COMPLETED)
                .totalAmount(380000.0)
                .createdAt(LocalDateTime.of(2026, 11, 20, 9, 0))
                .updatedAt(LocalDateTime.of(2026, 11, 20, 10, 0))
                .build();
        when(customerOrderRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(order1, orderCancelled, orderOld));

        // PO fallback cho gas45: 900.000 đ/bình
        PurchaseOrder poReceived = PurchaseOrder.builder()
                .id(UUID.randomUUID())
                .status(PurchaseOrderStatus.RECEIVED)
                .items(List.of(PurchaseOrderItem.builder()
                        .inventory(gas45)
                        .unitPrice(900000.0)
                        .build()))
                .build();
        when(purchaseOrderRepository.findByStatusOrderByOrderDateDesc(PurchaseOrderStatus.RECEIVED))
                .thenReturn(List.of(poReceived));

        // Phiếu giao hợp lệ trong kỳ + 1 phiếu giao thất bại bị loại
        DeliveryReport r1 = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .customerOrderId(orderInRangeId)
                .reportDate(LocalDate.of(2026, 12, 10))
                .inventory(gas12)
                .quantity(2)
                .total(760000.0)
                .actualReceived(500000.0)
                .paymentStatus(PaymentStatus.DEBT)
                .deliveryResult(DeliveryResult.DELIVERED)
                .build();
        DeliveryReport r2 = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .reportDate(LocalDate.of(2026, 12, 15))
                .inventory(gas45)
                .quantity(1)
                .total(1350000.0)
                .actualReceived(1350000.0)
                .paymentStatus(PaymentStatus.PAID)
                .deliveryResult(DeliveryResult.DELIVERED)
                .build();
        DeliveryReport rFailed = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .reportDate(LocalDate.of(2026, 12, 16))
                .inventory(gas12)
                .quantity(1)
                .total(380000.0)
                .actualReceived(0.0)
                .paymentStatus(PaymentStatus.PAID)
                .deliveryResult(DeliveryResult.FAILED)
                .build();
        when(deliveryReportRepository.findAllByReportDateBetweenWithDetails(start, end))
                .thenReturn(List.of(r1, r2, rFailed));
        when(deliveryReportRepository.findAll()).thenReturn(List.of(r1, r2, rFailed));
        when(deliveryReportRepository.findByPaymentStatusIn(any())).thenReturn(List.of(r1));

        // Chi phí vận hành: 120.000 trong kỳ + 300.000 ngoài tương lai (sau endDate)
        Expense e1 = Expense.builder().amount(120000.0).expenseDate(LocalDate.of(2026, 12, 15)).build();
        Expense eFuture = Expense.builder().amount(300000.0).expenseDate(LocalDate.of(2026, 12, 30)).build();
        when(expenseRepository.findByExpenseDateBetween(start, end)).thenReturn(List.of(e1));
        when(expenseRepository.findAll()).thenReturn(List.of(e1, eFuture));

        // Hóa đơn NCC: 1 PAID (400.000), 1 RECORDED chưa trả (600.000)
        SupplierInvoice invPaid = SupplierInvoice.builder()
                .status(SupplierInvoiceStatus.PAID)
                .invoiceDate(LocalDate.of(2026, 12, 12))
                .totalAmount(400000.0)
                .build();
        SupplierInvoice invRecorded = SupplierInvoice.builder()
                .status(SupplierInvoiceStatus.RECORDED)
                .invoiceDate(LocalDate.of(2026, 12, 18))
                .totalAmount(600000.0)
                .build();
        when(supplierInvoiceRepository.findByStatus(SupplierInvoiceStatus.PAID)).thenReturn(List.of(invPaid));
        when(supplierInvoiceRepository.findByStatus(SupplierInvoiceStatus.RECORDED)).thenReturn(List.of(invRecorded));

        // Khách active, low stock, pending approvals
        Customer active1 = Customer.builder().id(UUID.randomUUID()).user(User.builder().status(UserStatus.ACTIVE).build()).build();
        Customer activeOffline = Customer.builder().id(UUID.randomUUID()).user(null).build();
        Customer locked = Customer.builder().id(UUID.randomUUID()).user(User.builder().status(UserStatus.INACTIVE).build()).build();
        when(customerRepository.findAll()).thenReturn(List.of(active1, activeOffline, locked));
        when(inventoryRepository.findLowStockInventories()).thenReturn(List.of(gas12));
        when(approvalRequestRepository.findByStatusOrderByRequestedAtDesc(ApprovalStatus.PENDING))
                .thenReturn(List.of(new ApprovalRequest(), new ApprovalRequest()));

        Map<String, Object> summary = service.getSummary(start, end);
        assertEquals(1, summary.get("totalOrders")); // chỉ order1 trong kỳ & không CANCELLED
        assertEquals(new BigDecimal("2110000.00"), summary.get("totalRevenue")); // 760k + 1350k
        assertEquals(2, summary.get("activeCustomers"));
        assertEquals(1, summary.get("lowStockItems"));
        assertEquals(2, summary.get("pendingApprovals"));
        assertEquals(2, summary.get("deliveryBillsCount"));
        assertEquals(3, summary.get("deliveredQuantity"));
        assertEquals(new BigDecimal("1850000.00"), summary.get("actualCollectedAmount")); // 500k + 1350k
        assertEquals(new BigDecimal("260000.00"), summary.get("periodDebtAmount")); // 760k - 500k

        // COGS = 2*250k + 1*900k = 1.400.000; GrossProfit = 2.110.000 - 1.400.000 = 710.000
        @SuppressWarnings("unchecked")
        Map<String, Object> finSummary = (Map<String, Object>) summary.get("financial");
        assertEquals(new BigDecimal("1400000.00"), finSummary.get("totalCost"));
        assertEquals(new BigDecimal("710000.00"), finSummary.get("grossProfit"));

        Map<String, Object> financial = service.getFinancial(start, end);
        assertEquals(new BigDecimal("2110000.00"), financial.get("revenue"));
        assertEquals(new BigDecimal("1400000.00"), financial.get("cogs"));
        assertEquals(new BigDecimal("120000.00"), financial.get("operatingExpense"));
        // NetProfit = 2.110.000 - 1.400.000 - 120.000 = 590.000
        assertEquals(new BigDecimal("590000.00"), financial.get("netProfit"));
        // CashBalance = 1.850.000 (thu) - 120.000 (chi đến endDate) - 400.000 (HĐ NCC PAID) = 1.330.000
        assertEquals(new BigDecimal("1330000.00"), financial.get("cashBalance"));
        assertEquals(new BigDecimal("260000.00"), financial.get("accountsReceivable"));
        assertEquals(new BigDecimal("600000.00"), financial.get("accountsPayable"));
    }

    @Test
    @DisplayName("Che dữ liệu giá vốn & lợi nhuận khi thiếu quyền COST_VIEW / PROFIT_VIEW")
    void masksCostAndProfitWhenPermissionsMissing() {
        authenticateWith("PERM_DASHBOARD_VIEW", "PERM_FINANCIAL_DASHBOARD_VIEW"); // không có COST_VIEW / PROFIT_VIEW
        LocalDate today = LocalDate.of(2026, 12, 23);

        Inventory gas12 = Inventory.builder().id(UUID.randomUUID()).costPrice(250000.0).build();
        DeliveryReport r = DeliveryReport.builder()
                .reportDate(today).inventory(gas12).quantity(1).total(380000.0).actualReceived(380000.0)
                .deliveryResult(DeliveryResult.DELIVERED).build();
        when(deliveryReportRepository.findAllByReportDateBetweenWithDetails(today, today)).thenReturn(List.of(r));
        when(deliveryReportRepository.findAll()).thenReturn(List.of(r));

        Map<String, Object> summary = service.getSummary(today, today);
        assertEquals(new BigDecimal("380000.00"), summary.get("totalRevenue"));
        @SuppressWarnings("unchecked")
        Map<String, Object> finSummary = (Map<String, Object>) summary.get("financial");
        assertNull(finSummary.get("totalCost"));
        assertNull(finSummary.get("grossProfit"));
        assertEquals(true, finSummary.get("maskedCost"));
        assertEquals(true, finSummary.get("maskedProfit"));

        Map<String, Object> financial = service.getFinancial(today, today);
        assertEquals(new BigDecimal("380000.00"), financial.get("revenue"));
        assertNull(financial.get("cogs"));
        assertNull(financial.get("netProfit"));
        assertEquals(true, financial.get("maskedCost"));
        assertEquals(true, financial.get("maskedProfit"));
    }

    @Test
    @DisplayName("Khoảng ngày ngược (startDate > endDate) ném BadRequestException")
    void invalidDateRangeRejected() {
        assertThrows(BadRequestException.class, () ->
                service.getSummary(LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 20)));
    }
}
