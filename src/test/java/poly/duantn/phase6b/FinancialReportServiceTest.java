package poly.duantn.phase6b;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import poly.duantn.dto.FinancialReportResponse;
import poly.duantn.entity.ApprovalRequest;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.EmptyShellPurchase;
import poly.duantn.entity.Expense;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.ApprovalRequestRepository;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.EmptyShellPurchaseRepository;
import poly.duantn.repository.ExpenseRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierInvoiceRepository;
import poly.duantn.service.impl.FinancialReportServiceImpl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FinancialReportServiceTest {

    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private EmptyShellPurchaseRepository emptyShellPurchaseRepository;
    @Mock private SupplierInvoiceRepository supplierInvoiceRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private ApprovalRequestRepository approvalRequestRepository;

    private FinancialReportServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FinancialReportServiceImpl(
                deliveryReportRepository, expenseRepository, emptyShellPurchaseRepository,
                supplierInvoiceRepository, customerOrderRepository, inventoryRepository,
                approvalRequestRepository);

        DeliveryReport decSplit = DeliveryReport.builder()
                .reportDate(LocalDate.of(2026, 12, 10))
                .total(500_000.0)
                .actualReceived(300_000.0)
                .cashReceived(200_000.0)
                .transferReceived(100_000.0)
                .paymentStatus(PaymentStatus.DEBT)
                .quantity(2)
                .build();
        DeliveryReport decLegacyTransfer = DeliveryReport.builder()
                .reportDate(LocalDate.of(2026, 12, 15))
                .total(200_000.0)
                .actualReceived(200_000.0)
                .paymentStatus(PaymentStatus.TRANSFER)
                .quantity(1)
                .build();
        DeliveryReport novPaid = DeliveryReport.builder()
                .reportDate(LocalDate.of(2026, 11, 20))
                .total(100_000.0)
                .actualReceived(100_000.0)
                .paymentStatus(PaymentStatus.PAID)
                .quantity(1)
                .build();
        when(deliveryReportRepository.findAll()).thenReturn(List.of(decSplit, decLegacyTransfer, novPaid));

        when(expenseRepository.findAll()).thenReturn(List.of(
                Expense.builder().expenseDate(LocalDate.of(2026, 12, 5)).amount(50_000.0).build(),
                Expense.builder().expenseDate(LocalDate.of(2026, 11, 5)).amount(20_000.0).build()));

        EmptyShellPurchase decPurchase = EmptyShellPurchase.builder()
                .purchaseDate(LocalDate.of(2026, 12, 12))
                .totalAmount(120_000.0)
                .paidAmount(70_000.0)
                .build();
        EmptyShellPurchase novPurchase = EmptyShellPurchase.builder()
                .purchaseDate(LocalDate.of(2026, 11, 12))
                .totalAmount(30_000.0)
                .paidAmount(30_000.0)
                .build();
        when(emptyShellPurchaseRepository.findAll()).thenReturn(List.of(decPurchase, novPurchase));

        Supplier supplier = Supplier.builder().id(UUID.randomUUID()).name("NCC").build();
        SupplierInvoice gasRecorded = SupplierInvoice.builder()
                .invoiceDate(LocalDate.of(2026, 12, 8))
                .totalAmount(100_000.0)
                .status(SupplierInvoiceStatus.RECORDED)
                .supplier(supplier)
                .build();
        SupplierInvoice shellRecorded = SupplierInvoice.builder()
                .invoiceDate(LocalDate.of(2026, 12, 12))
                .totalAmount(50_000.0)
                .status(SupplierInvoiceStatus.RECORDED)
                .supplier(supplier)
                .emptyShellPurchase(decPurchase)
                .build();
        SupplierInvoice novPaidInvoice = SupplierInvoice.builder()
                .invoiceDate(LocalDate.of(2026, 11, 9))
                .totalAmount(40_000.0)
                .status(SupplierInvoiceStatus.PAID)
                .supplier(supplier)
                .build();
        SupplierInvoice draftInvoice = SupplierInvoice.builder()
                .invoiceDate(LocalDate.of(2026, 12, 9))
                .totalAmount(99_999.0)
                .status(SupplierInvoiceStatus.DRAFT)
                .supplier(supplier)
                .build();
        when(supplierInvoiceRepository.findAll()).thenReturn(
                List.of(gasRecorded, shellRecorded, novPaidInvoice, draftInvoice));

        UUID customerA = UUID.randomUUID();
        UUID customerB = UUID.randomUUID();
        when(customerOrderRepository.findAll()).thenReturn(List.of(
                CustomerOrderEntity.builder()
                        .customer(Customer.builder().id(customerA).build())
                        .createdAt(LocalDateTime.of(2026, 12, 3, 9, 0)).build(),
                CustomerOrderEntity.builder()
                        .customer(Customer.builder().id(customerB).build())
                        .createdAt(LocalDateTime.of(2026, 12, 4, 10, 0)).build(),
                CustomerOrderEntity.builder()
                        .customer(Customer.builder().id(customerA).build())
                        .createdAt(LocalDateTime.of(2026, 11, 4, 10, 0)).build()));

        when(inventoryRepository.findLowStockInventories()).thenReturn(List.of(
                Inventory.builder().id(UUID.randomUUID()).build(),
                Inventory.builder().id(UUID.randomUUID()).build(),
                Inventory.builder().id(UUID.randomUUID()).build()));
        when(approvalRequestRepository.findByStatusOrderByRequestedAtDesc(ApprovalStatus.PENDING)).thenReturn(List.of(
                ApprovalRequest.builder().build(),
                ApprovalRequest.builder().build()));
    }

    @Test
    @DisplayName("Tổng hợp doanh thu/chi phí/lợi nhuận kỳ và tháng từ dữ liệu thực tế")
    void buildReport_calculatesRevenueExpenseProfitAndBalances() {
        FinancialReportResponse r = service.buildReport(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertEquals("2026-12", r.getMonthLabel());
        assertEquals("2026-12-01 to 2026-12-31", r.getPeriod());
        // Doanh thu kỳ: 500k + 200k
        assertEquals(700_000.0, r.getTotalRevenue());
        // Tách tiền mặt/chuyển khoản: report mới (200k/100k) + legacy TRANSFER (0/200k)
        assertEquals(200_000.0, r.getCashReceived());
        assertEquals(300_000.0, r.getTransferReceived());
        assertEquals(200_000.0, r.getPeriodReceivable());
        assertEquals(2, r.getDeliveryCount());
        assertEquals(3, r.getDeliveredQuantity());
        // Chi phí kỳ: vận hành 50k + mua vỏ 120k + hóa đơn khí 100k (bỏ hóa đơn gắn mua vỏ & DRAFT)
        assertEquals(50_000.0, r.getOperatingExpense());
        assertEquals(120_000.0, r.getShellPurchaseCost());
        assertEquals(100_000.0, r.getSupplierInvoiceCost());
        assertEquals(220_000.0, r.getCogs());
        assertEquals(270_000.0, r.getTotalExpense());
        assertEquals(480_000.0, r.getGrossProfit());
        assertEquals(430_000.0, r.getNetProfit());
        // Tháng 12 trùng kỳ
        assertEquals(700_000.0, r.getMonthlyRevenue());
        assertEquals(270_000.0, r.getMonthlyExpense());
        assertEquals(430_000.0, r.getMonthlyProfit());
        // Số dư toàn thời gian: phải thu 200k; phải trả 100k + 50k = 150k
        assertEquals(200_000.0, r.getAccountsReceivable());
        assertEquals(150_000.0, r.getAccountsPayable());
        // Tiền mặt: vào 600k - chi phí 70k - trả mua vỏ 100k - hóa đơn PAID 40k = 390k
        assertEquals(390_000.0, r.getCashBalance());
        // Đơn hàng & vận hành
        assertEquals(2, r.getTotalOrders());
        assertEquals(2, r.getActiveCustomers());
        assertEquals(3, r.getLowStockItems());
        assertEquals(2, r.getPendingApprovals());
    }

    @Test
    @DisplayName("Không truyền ngày: tính toàn thời gian")
    void buildReport_withoutDates_usesAllTime() {
        FinancialReportResponse r = service.buildReport(null, null);
        assertEquals("ALL_TIME", r.getPeriod());
        assertEquals(800_000.0, r.getTotalRevenue());
        // Toàn thời gian chi phí: 70k + 120k+30k + 100k+40k = 360k
        assertEquals(360_000.0, r.getTotalExpense());
        assertEquals(440_000.0, r.getNetProfit());
        assertEquals(3, r.getTotalOrders());
        assertEquals(2, r.getActiveCustomers());
    }

    @Test
    @DisplayName("Ngày bắt đầu sau ngày kết thúc: báo lỗi")
    void buildReport_invalidRange_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.buildReport(
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)));
    }
}
