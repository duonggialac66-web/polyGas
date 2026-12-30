package poly.duantn.phase3;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.CloseShiftRequest;
import poly.duantn.dto.ShiftDataResponse;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Expense;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Payment;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.SettlementStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CashSettlementRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.ExpenseRepository;
import poly.duantn.repository.MonthlySalaryInputRepository;
import poly.duantn.repository.PaymentRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.RevenueSummaryService;
import poly.duantn.service.impl.CashSettlementServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Phase 3 - P3-6: Đối soát ca COD, chênh lệch thiếu/thừa, confirm 2 lần.
 */
@ExtendWith(MockitoExtension.class)
class CashSettlementServiceTest {

    @Mock private CashSettlementRepository cashSettlementRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private UserRepository userRepository;
    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private MonthlySalaryInputRepository monthlySalaryInputRepository;
    @Mock private RevenueSummaryService revenueSummaryService;

    @InjectMocks private CashSettlementServiceImpl service;

    @Test
    @DisplayName("TC-P3-6: Mở phiếu đối soát gom đúng các khoản shipper đang giữ")
    void createSettlement_sumsUnreconciledPayments() {
        UUID shipperId = UUID.randomUUID();
        User shipper = User.builder().id(shipperId).username("shipper01").name("Shipper").build();
        Payment p1 = Payment.builder().id(UUID.randomUUID()).amount(100_000.0)
                .collectionStatus(PaymentCollectionStatus.COLLECTED_BY_SHIPPER).build();
        Payment p2 = Payment.builder().id(UUID.randomUUID()).amount(200_000.0)
                .collectionStatus(PaymentCollectionStatus.COLLECTED_BY_SHIPPER).build();

        when(userRepository.findById(shipperId)).thenReturn(Optional.of(shipper));
        when(cashSettlementRepository.findByShipperIdAndDate(shipperId, LocalDate.now()))
                .thenReturn(Optional.empty());
        when(paymentRepository.findUnreconciledByShipperId(shipperId)).thenReturn(List.of(p1, p2));
        when(cashSettlementRepository.save(any(CashSettlement.class))).thenAnswer(i -> i.getArgument(0));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        CashSettlement settlement = service.createSettlement(shipperId, null, "Ca chiều", "admin");

        assertEquals(300_000.0, settlement.getExpectedAmount(), 0.001);
        assertEquals(300_000.0, settlement.getCollectedAmount(), 0.001);
        assertEquals(-300_000.0, settlement.getDifference(), 0.001);
        assertEquals(SettlementStatus.OPEN, settlement.getStatus());
        assertSame(settlement, p1.getSettlement());
        assertSame(settlement, p2.getSettlement());
        assertEquals(2, settlement.getPayments().size());
    }

    @Test
    @DisplayName("TC-P3-6: Không mở trùng phiếu đối soát đang xử lý")
    void createSettlement_rejectsDuplicate() {
        UUID shipperId = UUID.randomUUID();
        CashSettlement existing = CashSettlement.builder()
                .id(UUID.randomUUID()).status(SettlementStatus.PENDING_CONFIRM).build();

        when(userRepository.findById(shipperId))
                .thenReturn(Optional.of(User.builder().id(shipperId).build()));
        when(cashSettlementRepository.findByShipperIdAndDate(shipperId, LocalDate.now()))
                .thenReturn(Optional.of(existing));

        assertThrows(BadRequestException.class,
                () -> service.createSettlement(shipperId, null, null, "admin"));
        verify(cashSettlementRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P3-6: Đối soát thiếu tiền lưu chênh lệch âm và chờ xác nhận")
    void reconcile_shortage() {
        CashSettlement settlement = openSettlement(300_000.0);
        when(cashSettlementRepository.findById(settlement.getId())).thenReturn(Optional.of(settlement));
        when(cashSettlementRepository.save(any(CashSettlement.class))).thenAnswer(i -> i.getArgument(0));

        CashSettlement result = service.reconcile(settlement.getId(), 250_000.0, "Thiếu 50k", "admin");

        assertEquals(-50_000.0, result.getDifference(), 0.001);
        assertEquals(250_000.0, result.getSubmittedAmount(), 0.001);
        assertEquals(SettlementStatus.PENDING_CONFIRM, result.getStatus());
        assertTrue(result.getNote().contains("Thiếu 50k"));
    }

    @Test
    @DisplayName("TC-P3-6: Đối soát thừa tiền lưu chênh lệch dương")
    void reconcile_surplus() {
        CashSettlement settlement = openSettlement(300_000.0);
        when(cashSettlementRepository.findById(settlement.getId())).thenReturn(Optional.of(settlement));
        when(cashSettlementRepository.save(any(CashSettlement.class))).thenAnswer(i -> i.getArgument(0));

        CashSettlement result = service.reconcile(settlement.getId(), 320_000.0, "Thừa 20k", "admin");

        assertEquals(20_000.0, result.getDifference(), 0.001);
        assertEquals(SettlementStatus.PENDING_CONFIRM, result.getStatus());
    }

    @Test
    @DisplayName("TC-P3-6: Confirm lần 1 đối soát giao dịch, lần 2 bị chặn")
    void confirm_twiceIsRejected() {
        CashSettlement settlement = openSettlement(300_000.0);
        settlement.setSubmittedAmount(300_000.0);
        settlement.setStatus(SettlementStatus.PENDING_CONFIRM);
        User admin = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").build();
        Payment p1 = Payment.builder().id(UUID.randomUUID()).amount(300_000.0)
                .collectionStatus(PaymentCollectionStatus.COLLECTED_BY_SHIPPER).build();

        when(cashSettlementRepository.findById(settlement.getId())).thenReturn(Optional.of(settlement));
        when(cashSettlementRepository.save(any(CashSettlement.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(paymentRepository.findBySettlementId(settlement.getId())).thenReturn(List.of(p1));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        when(monthlySalaryInputRepository.findByEmployeeIdAndMonth(any(), anyString()))
                .thenReturn(Optional.empty());
        when(monthlySalaryInputRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        CashSettlement confirmed = service.confirm(settlement.getId(), "admin");

        assertEquals(SettlementStatus.CONFIRMED, confirmed.getStatus());
        assertNotNull(confirmed.getConfirmedAt());
        assertEquals(PaymentCollectionStatus.RECONCILED, p1.getCollectionStatus());
        verify(revenueSummaryService, times(1)).recordCashSettlementRevenue(
                eq(settlement.getSettlementDate()),
                eq(settlement.getShipper()),
                any(BigDecimal.class),
                any(BigDecimal.class),
                eq(settlement.getId()),
                eq(1));
        assertThrows(BadRequestException.class, () -> service.confirm(settlement.getId(), "admin"));
        verifyNoMoreInteractions(revenueSummaryService);
    }

    @Test
    @DisplayName("BUG-SHP-01: Kết ca đơn thanh toán hỗn hợp (TM + CK) chỉ tính tiền mặt vào expectedAmount")
    void getShiftData_mixedCashAndTransfer_countsOnlyCashInExpectedAmount() {
        UUID shipperId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 30);
        User shipper = User.builder().id(shipperId).username("shipper01").name("Shipper 01").build();
        Inventory inv = Inventory.builder().id(UUID.randomUUID()).containerType("12kg").build();

        DeliveryReport mixedReport = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .employee(shipper)
                .customerName("Khách A")
                .inventory(inv)
                .quantity(3)
                .unitPrice(100_000.0)
                .total(300_000.0)
                .actualReceived(250_000.0)
                .cashReceived(100_000.0)
                .transferReceived(150_000.0)
                .paymentStatus(PaymentStatus.TRANSFER)
                .reportDate(date)
                .build();

        DeliveryReport legacyTransferReport = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .employee(shipper)
                .customerName("Khách B")
                .inventory(inv)
                .quantity(2)
                .unitPrice(100_000.0)
                .total(200_000.0)
                .actualReceived(200_000.0)
                .cashReceived(null)
                .transferReceived(null)
                .paymentStatus(PaymentStatus.TRANSFER)
                .reportDate(date)
                .build();

        Expense expense = Expense.builder()
                .id(UUID.randomUUID())
                .amount(20_000.0)
                .description("Xăng xe")
                .build();

        when(userRepository.findById(shipperId)).thenReturn(Optional.of(shipper));
        when(deliveryReportRepository.findByEmployeeIdAndReportDate(shipperId, date))
                .thenReturn(List.of(mixedReport, legacyTransferReport));
        when(expenseRepository.findActiveByEmployeeIdAndExpenseDate(shipperId, date))
                .thenReturn(List.of(expense));

        ShiftDataResponse shiftData = service.getShiftData(shipperId, date);

        assertEquals(2, shiftData.getDeliveryCount());
        assertEquals(0, BigDecimal.valueOf(100_000.0).compareTo(shiftData.getTotalCollected()));
        assertEquals(0, BigDecimal.valueOf(350_000.0).compareTo(shiftData.getTotalTransfer()));
        assertEquals(0, BigDecimal.valueOf(20_000.0).compareTo(shiftData.getTotalExpenses()));
        assertEquals(0, BigDecimal.valueOf(80_000.0).compareTo(shiftData.getExpectedAmount()));
    }

    @Test
    @DisplayName("BUG-SHP-02: closeShift không ghi doanh thu sớm; chỉ confirm mới ghi doanh thu 1 lần")
    void closeShift_doesNotRecordRevenue_andConfirmRecordsRevenueOnce() {
        UUID shipperId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 30);
        User shipper = User.builder().id(shipperId).username("shipper01").name("Shipper 01").build();
        User admin = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").build();
        Inventory inv = Inventory.builder().id(UUID.randomUUID()).containerType("12kg").build();

        DeliveryReport cashPlusTransfer = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .employee(shipper)
                .customerName("Khách C")
                .inventory(inv)
                .quantity(2)
                .unitPrice(150_000.0)
                .total(300_000.0)
                .actualReceived(300_000.0)
                .cashReceived(120_000.0)
                .transferReceived(180_000.0)
                .paymentStatus(PaymentStatus.TRANSFER)
                .reportDate(date)
                .build();

        when(userRepository.findById(shipperId)).thenReturn(Optional.of(shipper));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(cashSettlementRepository.findByShipperIdAndDate(shipperId, date)).thenReturn(Optional.empty());
        when(deliveryReportRepository.findByEmployeeIdAndReportDate(shipperId, date))
                .thenReturn(List.of(cashPlusTransfer));
        when(expenseRepository.findActiveByEmployeeIdAndExpenseDate(shipperId, date))
                .thenReturn(List.of());
        when(cashSettlementRepository.save(any(CashSettlement.class))).thenAnswer(invocation -> {
            CashSettlement cs = invocation.getArgument(0);
            if (cs.getId() == null) {
                cs.setId(UUID.randomUUID());
            }
            return cs;
        });

        CloseShiftRequest closeRequest = CloseShiftRequest.builder()
                .employeeId(shipperId)
                .settlementDate(date)
                .expectedAmount(BigDecimal.valueOf(120_000.0))
                .submittedAmount(BigDecimal.valueOf(120_000.0))
                .notes("Kết ca tối")
                .build();

        CashSettlement pending = service.closeShift(closeRequest, "shipper01");

        assertEquals(SettlementStatus.PENDING_CONFIRM, pending.getStatus());
        assertEquals(120_000.0, pending.getTotalCollected(), 0.001);
        assertEquals(180_000.0, pending.getTotalTransfer(), 0.001);
        assertEquals(120_000.0, pending.getExpectedAmount(), 0.001);
        assertEquals(0.0, pending.getDifference(), 0.001);
        // closeShift chưa được phép ghi doanh thu
        verify(revenueSummaryService, never()).recordCashSettlementRevenue(
                any(), any(), any(), any(), any(), any());

        // Khi admin confirm mới ghi doanh thu 1 lần
        when(cashSettlementRepository.findById(pending.getId())).thenReturn(Optional.of(pending));
        when(paymentRepository.findBySettlementId(pending.getId())).thenReturn(List.of());

        CashSettlement confirmed = service.confirm(pending.getId(), "admin");

        assertEquals(SettlementStatus.CONFIRMED, confirmed.getStatus());
        verify(revenueSummaryService, times(1)).recordCashSettlementRevenue(
                eq(date),
                eq(shipper),
                eq(BigDecimal.valueOf(120_000.0)),
                eq(BigDecimal.valueOf(0.0)),
                eq(pending.getId()),
                eq(1));
    }

    @Test
    @DisplayName("TC-P3-6: Từ chối đối soát mở lại giao dịch để lập phiếu mới")
    void reject_reopensPayments() {
        CashSettlement settlement = openSettlement(300_000.0);
        settlement.setSubmittedAmount(250_000.0);
        settlement.setStatus(SettlementStatus.PENDING_CONFIRM);
        Payment p1 = Payment.builder().id(UUID.randomUUID()).amount(300_000.0)
                .collectionStatus(PaymentCollectionStatus.COLLECTED_BY_SHIPPER)
                .settlement(settlement).build();

        when(cashSettlementRepository.findById(settlement.getId())).thenReturn(Optional.of(settlement));
        when(cashSettlementRepository.save(any(CashSettlement.class))).thenAnswer(i -> i.getArgument(0));
        when(paymentRepository.findBySettlementId(settlement.getId())).thenReturn(List.of(p1));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        CashSettlement rejected = service.reject(settlement.getId(), "Đếm lại", "admin");

        assertEquals(SettlementStatus.REJECTED, rejected.getStatus());
        assertNull(p1.getSettlement());
        assertTrue(rejected.getNote().contains("Đếm lại"));
    }

    private CashSettlement openSettlement(double expected) {
        return CashSettlement.builder()
                .id(UUID.randomUUID())
                .shipper(User.builder().id(UUID.randomUUID()).username("shipper01").build())
                .settlementDate(LocalDate.now())
                .expectedAmount(expected)
                .collectedAmount(expected)
                .submittedAmount(0.0)
                .difference(-expected)
                .status(SettlementStatus.OPEN)
                .build();
    }
}
