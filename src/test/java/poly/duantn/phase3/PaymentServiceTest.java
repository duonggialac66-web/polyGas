package poly.duantn.phase3;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.Payment;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.PaymentRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.impl.PaymentServiceImpl;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Phase 3 - P3-6: Thu tiền COD, nộp quỹ, chống trùng.
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private PaymentServiceImpl paymentService;

    @Test
    @DisplayName("TC-P3-6: Thu đủ tiền COD tạo giao dịch COLLECTED_BY_SHIPPER")
    void recordCollection_fullAmount() {
        UUID orderId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper").build();
        Customer customer = Customer.builder().id(UUID.randomUUID()).name("Khách A").build();
        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .id(orderId).orderCode("KH-001").customer(customer).build();

        when(paymentRepository.existsByIdempotencyKey("PAY:1")).thenReturn(false);
        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        Payment payment = paymentService.recordCollection(
                orderId, 200_000.0, PaymentMethod.CASH, null, "Thu đơn KH-001", "shipper01", "PAY:1");

        assertEquals(200_000.0, payment.getAmount());
        assertEquals(PaymentCollectionStatus.COLLECTED_BY_SHIPPER, payment.getCollectionStatus());
        assertEquals(customer, payment.getCustomer());
        assertEquals(shipper, payment.getCollectedBy());
        assertEquals("PAY:1", payment.getIdempotencyKey());
    }

    @Test
    @DisplayName("TC-P3-6: Retry cùng idempotency key không tạo giao dịch mới")
    void recordCollection_isIdempotent() {
        UUID orderId = UUID.randomUUID();
        Payment existing = Payment.builder().id(UUID.randomUUID()).idempotencyKey("PAY:1").amount(100_000.0).build();

        when(paymentRepository.existsByIdempotencyKey("PAY:1")).thenReturn(true);
        when(paymentRepository.findByIdempotencyKey("PAY:1")).thenReturn(Optional.of(existing));

        Payment result = paymentService.recordCollection(
                orderId, 100_000.0, PaymentMethod.CASH, null, null, "shipper01", "PAY:1");

        assertSame(existing, result);
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(customerOrderRepository, userRepository);
    }

    @Test
    @DisplayName("TC-P3-6: Nộp đủ quỹ chuyển SUBMITTED")
    void submitToFund_exactAmount() {
        Payment payment = Payment.builder()
                .id(UUID.randomUUID())
                .amount(300_000.0)
                .collectionStatus(PaymentCollectionStatus.COLLECTED_BY_SHIPPER)
                .build();
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        Payment saved = paymentService.submitToFund(payment.getId(), 300_000.0, "shipper01");

        assertEquals(PaymentCollectionStatus.SUBMITTED, saved.getCollectionStatus());
    }

    @Test
    @DisplayName("TC-P3-6: Nộp thiếu quỹ chuyển DISCREPANCY và lưu vết chênh lệch")
    void submitToFund_shortage() {
        Payment payment = Payment.builder()
                .id(UUID.randomUUID())
                .amount(300_000.0)
                .collectionStatus(PaymentCollectionStatus.COLLECTED_BY_SHIPPER)
                .build();
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        Payment saved = paymentService.submitToFund(payment.getId(), 250_000.0, "shipper01");

        assertEquals(PaymentCollectionStatus.DISCREPANCY, saved.getCollectionStatus());
        assertTrue(saved.getNote().contains("lệch"));
        assertTrue(saved.getNote().contains("50"));
    }

    @Test
    @DisplayName("TC-P3-6: Không cho nộp quỹ giao dịch đã đối soát")
    void submitToFund_rejectsReconciled() {
        Payment payment = Payment.builder()
                .id(UUID.randomUUID())
                .amount(100_000.0)
                .collectionStatus(PaymentCollectionStatus.RECONCILED)
                .build();
        when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));

        assertThrows(BadRequestException.class,
                () -> paymentService.submitToFund(payment.getId(), 100_000.0, "shipper01"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P3-6: Số tiền thu phải lớn hơn 0")
    void recordCollection_rejectsNonPositive() {
        assertThrows(BadRequestException.class, () -> paymentService.recordCollection(
                UUID.randomUUID(), 0.0, PaymentMethod.CASH, null, null, "shipper01", "PAY:0"));
        verify(paymentRepository, never()).existsByIdempotencyKey(anyString());
    }
}
