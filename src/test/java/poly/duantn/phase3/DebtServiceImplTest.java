package poly.duantn.phase3;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.service.impl.DebtServiceImpl;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DebtServiceImplTest {

    @Mock
    private DeliveryReportRepository deliveryReportRepository;

    @Mock
    private CustomerOrderRepository customerOrderRepository;

    @InjectMocks
    private DebtServiceImpl debtService;

    @Test
    void getDebts_includesUnconfirmedTransferAsOutstandingDebt() {
        DeliveryReport transferReport = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .paymentStatus(PaymentStatus.TRANSFER)
                .total(1_234_567_890.0)
                .actualReceived(0.0)
                .build();
        when(deliveryReportRepository.findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER)))
                .thenReturn(List.of(transferReport));

        var debts = debtService.getDebts(null, null);

        assertEquals(1, debts.size());
        assertEquals(1_234_567_890.0, debts.get(0).getRemainingDebt());
        assertEquals(0.0, debts.get(0).getActualReceived());
        verify(deliveryReportRepository).findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER));
    }

    @Test
    void getDebts_excludesFullyPaidTransfer() {
        DeliveryReport transferReport = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .paymentStatus(PaymentStatus.TRANSFER)
                .total(100_000.0)
                .actualReceived(100_000.0)
                .build();
        when(deliveryReportRepository.findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER)))
                .thenReturn(List.of(transferReport));

        assertEquals(0, debtService.getDebts(null, null).size());
    }

    @Test
    void getDebts_includesLinkedCustomerOrderCode() {
        UUID orderId = UUID.randomUUID();
        DeliveryReport transferReport = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .customerOrderId(orderId)
                .paymentStatus(PaymentStatus.TRANSFER)
                .total(200_000.0)
                .actualReceived(0.0)
                .build();
        when(deliveryReportRepository.findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER)))
                .thenReturn(List.of(transferReport));
        when(customerOrderRepository.findAllById(List.of(orderId)))
                .thenReturn(List.of(CustomerOrderEntity.builder()
                        .id(orderId)
                        .orderCode("ORD-20261217-FD7824")
                        .build()));

        var debts = debtService.getDebts(null, null);

        assertEquals("ORD-20261217-FD7824", debts.get(0).getOrderCode());
    }
}
