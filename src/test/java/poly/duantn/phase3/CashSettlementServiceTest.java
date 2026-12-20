package poly.duantn.phase3;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.Payment;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.SettlementStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CashSettlementRepository;
import poly.duantn.repository.MonthlySalaryInputRepository;
import poly.duantn.repository.PaymentRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.impl.CashSettlementServiceImpl;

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
    @Mock private MonthlySalaryInputRepository monthlySalaryInputRepository;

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

        CashSettlement confirmed = service.confirm(settlement.getId(), "admin");

        assertEquals(SettlementStatus.CONFIRMED, confirmed.getStatus());
        assertNotNull(confirmed.getConfirmedAt());
        assertEquals(PaymentCollectionStatus.RECONCILED, p1.getCollectionStatus());
        assertThrows(BadRequestException.class, () -> service.confirm(settlement.getId(), "admin"));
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
