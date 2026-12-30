package poly.duantn.phase3;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.PayDebtRequest;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.DataScope;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.service.DataScopeService;
import poly.duantn.service.impl.DebtServiceImpl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DebtServiceImplTest {

    @Mock
    private DeliveryReportRepository deliveryReportRepository;

    @Mock
    private CustomerOrderRepository customerOrderRepository;

    @Mock
    private DataScopeService dataScopeService;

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

    @Test
    void getDebts_partialMixedPaymentReturnsRemainingAndBreakdown() {
        UUID orderId = UUID.randomUUID();
        DeliveryReport mixedReport = DeliveryReport.builder()
                .id(UUID.randomUUID())
                .customerOrderId(orderId)
                .paymentStatus(PaymentStatus.TRANSFER)
                .total(300_000.0)
                .actualReceived(250_000.0)
                .cashReceived(100_000.0)
                .transferReceived(150_000.0)
                .build();
        when(deliveryReportRepository.findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER)))
                .thenReturn(List.of(mixedReport));
        when(customerOrderRepository.findAllById(List.of(orderId)))
                .thenReturn(List.of(CustomerOrderEntity.builder()
                        .id(orderId)
                        .orderCode("ORD-MIXED-001")
                        .build()));

        var debts = debtService.getDebts(null, null);

        assertEquals(1, debts.size());
        assertEquals(50_000.0, debts.get(0).getRemainingDebt());
        assertEquals(250_000.0, debts.get(0).getActualReceived());
        assertEquals(100_000.0, debts.get(0).getCashReceived());
        assertEquals(150_000.0, debts.get(0).getTransferReceived());
        assertEquals(PaymentStatus.TRANSFER, debts.get(0).getPaymentStatus());
        assertEquals("ORD-MIXED-001", debts.get(0).getOrderCode());
    }

    @Test
    void payDebt_addsCollectionToCashPartAndSettlesSplitReport() {
        UUID reportId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        DeliveryReport mixedReport = DeliveryReport.builder()
                .id(reportId)
                .customerOrderId(orderId)
                .paymentStatus(PaymentStatus.TRANSFER)
                .total(300_000.0)
                .actualReceived(250_000.0)
                .cashReceived(100_000.0)
                .transferReceived(150_000.0)
                .build();
        when(deliveryReportRepository.findById(reportId)).thenReturn(Optional.of(mixedReport));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(customerOrderRepository.findById(orderId))
                .thenReturn(Optional.of(CustomerOrderEntity.builder()
                        .id(orderId).orderCode("ORD-MIXED-001").build()));

        var result = debtService.payDebt(reportId,
                PayDebtRequest.builder().amountPaid(50_000.0).notes("Thu nốt").build());

        assertEquals(PaymentStatus.PAID, result.getPaymentStatus());
        assertEquals(0.0, result.getRemainingDebt());
        assertEquals(300_000.0, result.getActualReceived());
        assertEquals(150_000.0, result.getCashReceived());
        assertEquals(150_000.0, result.getTransferReceived());
        assertEquals("ORD-MIXED-001", result.getOrderCode());
    }

    @Test
    void payDebt_supportsTransferPaymentMethodAndRejectsOverpayment() {
        UUID reportId = UUID.randomUUID();
        DeliveryReport debtReport = DeliveryReport.builder()
                .id(reportId)
                .paymentStatus(PaymentStatus.DEBT)
                .total(200_000.0)
                .actualReceived(50_000.0)
                .cashReceived(50_000.0)
                .transferReceived(0.0)
                .build();
        when(deliveryReportRepository.findById(reportId)).thenReturn(Optional.of(debtReport));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(BadRequestException.class, () -> debtService.payDebt(reportId,
                PayDebtRequest.builder().amountPaid(160_000.0).paymentMethod(PaymentMethod.TRANSFER).build()));

        var result = debtService.payDebt(reportId,
                PayDebtRequest.builder().amountPaid(150_000.0).paymentMethod(PaymentMethod.TRANSFER).notes("CK VietQR").build());

        assertEquals(PaymentStatus.PAID, result.getPaymentStatus());
        assertEquals(0.0, result.getRemainingDebt());
        assertEquals(50_000.0, result.getCashReceived());
        assertEquals(150_000.0, result.getTransferReceived());
    }

    @Test
    void getDebts_shipperOnlySeesOwnReportsRegardlessOfRequestedEmployee() {
        UUID shipperId = UUID.randomUUID();
        UUID otherShipperId = UUID.randomUUID();
        DeliveryReport ownReport = debtReport(shipperId);
        DeliveryReport otherReport = debtReport(otherShipperId);
        when(dataScopeService.currentScope(PermissionCode.CUSTOMER_CREDIT_VIEW))
                .thenReturn(DataScope.ASSIGNED_RECORDS);
        when(dataScopeService.currentUserId()).thenReturn(shipperId);
        when(deliveryReportRepository.findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER)))
                .thenReturn(List.of(ownReport, otherReport));

        var debts = debtService.getDebts(null, otherShipperId);

        assertEquals(1, debts.size());
    }

    @Test
    void payDebt_shipperCannotCollectAnotherShippersReport() {
        UUID shipperId = UUID.randomUUID();
        UUID otherShipperId = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();
        DeliveryReport otherReport = debtReport(otherShipperId);
        otherReport.setId(reportId);
        when(dataScopeService.currentScope(PermissionCode.CUSTOMER_CREDIT_VIEW))
                .thenReturn(DataScope.ASSIGNED_RECORDS);
        when(dataScopeService.currentUserId()).thenReturn(shipperId);
        when(deliveryReportRepository.findById(reportId)).thenReturn(Optional.of(otherReport));

        assertThrows(BadRequestException.class, () -> debtService.payDebt(reportId,
                PayDebtRequest.builder().amountPaid(100_000.0).build()));
    }

    private DeliveryReport debtReport(UUID employeeId) {
        return DeliveryReport.builder()
                .employee(User.builder().id(employeeId).build())
                .paymentStatus(PaymentStatus.DEBT)
                .total(200_000.0)
                .actualReceived(0.0)
                .build();
    }
}
