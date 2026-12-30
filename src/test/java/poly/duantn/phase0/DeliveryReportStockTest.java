package poly.duantn.phase0;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.ShellReturnItem;
import poly.duantn.entity.Customer;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.CylinderService;
import poly.duantn.service.InventoryService;
import poly.duantn.service.PaymentService;
import poly.duantn.service.impl.DeliveryReportServiceImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 0 - P0-2: Phiếu giao gas lẻ phải trừ tồn và cộng vỏ.
 */
@ExtendWith(MockitoExtension.class)
class DeliveryReportStockTest {

    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private InventoryService inventoryService;
    @Mock private PaymentService paymentService;
    @Mock private CylinderService cylinderService;

    @InjectMocks private DeliveryReportServiceImpl service;

    @Test
    @DisplayName("TC-P0-2: Tạo phiếu giao gas trừ tồn đầy, gắn key theo phiếu và cộng vỏ rỗng")
    void createReport_decreasesStockAndIncreasesEmpty() {
        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Customer customer = Customer.builder().id(customerId).name("Khách B").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(4).build();

        DeliveryReportRequest request = DeliveryReportRequest.builder()
                .reportDate(LocalDate.now())
                .customerId(customerId)
                .inventoryId(inventoryId)
                .quantity(3)
                .emptyReturnedQty(2)
                .unitPrice(100_000.0)
                .total(300_000.0)
                .paymentStatus("PAID")
                .build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        doAnswer(invocation -> {
            CylinderCondition condition = invocation.getArgument(4);
            Integer added = invocation.getArgument(5);
            if (condition == CylinderCondition.GOOD && added != null) {
                inventory.setEmptyQuantity(inventory.getEmptyQuantity() + added);
            }
            return null;
        }).when(cylinderService).recordReturn(
                any(), isNull(), any(), any(), any(), anyInt(), any(), anyString(), anyString());
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.createReport(request, "shipper01");

        ArgumentCaptor<DeliveryReport> reportCaptor = ArgumentCaptor.forClass(DeliveryReport.class);
        verify(deliveryReportRepository).save(reportCaptor.capture());
        DeliveryReport saved = reportCaptor.getValue();
        assertNotNull(saved.getId());

        // P0-2: trừ tồn đúng loại bình, chứng từ trỏ về chính phiếu vừa tạo
        verify(inventoryService).decreaseStock(
                eq("12kg"),
                eq(3),
                eq(InventoryTransactionType.EXPORT),
                eq(InventoryReferenceType.DELIVERY_REPORT),
                eq(saved.getId().toString()),
                eq("DELIVERY_REPORT:" + saved.getId() + ":" + inventoryId + ":OUT"),
                eq("Giao hàng cho khách: Khách B"),
                eq(employee.getId()));

        verify(cylinderService).recordGiveOut(
                eq(customerId), isNull(), eq(inventoryId), eq("12kg"),
                eq(3), eq(0.0), eq("shipper01"),
                eq("CYLINDER:DR:" + saved.getId() + ":" + inventoryId + ":GIVE_OUT"));
        verify(cylinderService).recordReturn(
                eq(customerId), isNull(), eq(inventoryId), eq("12kg"),
                eq(CylinderCondition.GOOD), eq(2), eq(0.0), eq("shipper01"),
                eq("CYLINDER:DR:" + saved.getId() + ":" + inventoryId + ":RETURN_IN:GOOD"));
        assertEquals(6, inventory.getEmptyQuantity());
    }

    @Test
    @DisplayName("BUG-SHP-03: Giao trực tiếp tách CASH/TRANSFER ghi đủ Payment và công nợ vỏ + vỏ lạ")
    void createReport_recordsSplitPaymentsAndCylinderDebts() {
        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Customer customer = Customer.builder().id(customerId).name("Khách C").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(2).build();

        DeliveryReportRequest request = DeliveryReportRequest.builder()
                .reportDate(LocalDate.now())
                .customerId(customerId)
                .inventoryId(inventoryId)
                .quantity(2)
                .unitPrice(150_000.0)
                .total(300_000.0)
                .cashReceived(100_000.0)
                .transferReceived(150_000.0)
                .receiptUrl("/uploads/receipts/ck.jpg")
                .shellReturns(List.of(
                        ShellReturnItem.builder().inventoryId(inventoryId).quantity(1).damagedQty(0).build(),
                        ShellReturnItem.builder().isForeign(true).quantity(1).extraAmount(20_000.0).build()
                ))
                .build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DeliveryReportResponse response = service.createReport(request, "shipper01");

        assertEquals(PaymentStatus.TRANSFER, response.getPaymentStatus());
        // Tiền mặt = 100k + 20k bù vỏ lạ = 120k; chuyển khoản = 150k; tổng thu = 270k
        assertEquals(120_000.0, response.getCashReceived(), 0.001);
        assertEquals(150_000.0, response.getTransferReceived(), 0.001);
        assertEquals(270_000.0, response.getActualReceived(), 0.001);

        verify(paymentService).recordDeliveryReportCollection(
                any(DeliveryReport.class),
                eq(120_000.0),
                eq(PaymentMethod.CASH),
                isNull(),
                anyString(),
                eq("shipper01"),
                eq("PAYMENT:DELIVERY_REPORT:" + response.getId() + ":CASH"));
        verify(paymentService).recordDeliveryReportCollection(
                any(DeliveryReport.class),
                eq(150_000.0),
                eq(PaymentMethod.TRANSFER),
                eq("/uploads/receipts/ck.jpg"),
                anyString(),
                eq("shipper01"),
                eq("PAYMENT:DELIVERY_REPORT:" + response.getId() + ":TRANSFER"));

        verify(cylinderService).recordGiveOut(
                eq(customerId), isNull(), eq(inventoryId), eq("12kg"),
                eq(2), eq(0.0), eq("shipper01"), startsWith("CYLINDER:DR:"));
        verify(cylinderService).recordReturn(
                eq(customerId), isNull(), eq(inventoryId), eq("12kg"),
                eq(CylinderCondition.GOOD), eq(1), eq(0.0), eq("shipper01"),
                eq("CYLINDER:DR:" + response.getId() + ":" + inventoryId + ":RETURN_IN:GOOD"));
        verify(cylinderService).recordReturn(
                eq(customerId), isNull(), isNull(), isNull(),
                eq(CylinderCondition.FOREIGN), eq(1), eq(20_000.0), eq("shipper01"),
                eq("CYLINDER:DR:" + response.getId() + ":FOREIGN:1"));
    }

    @Test
    @DisplayName("TC-P0-2/P1-3: Hai phiếu cho cùng loại bình phải dùng 2 idempotency key khác nhau")
    void createReport_secondReportUsesDifferentIdempotencyKey() {
        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Customer customer = Customer.builder().id(customerId).name("Khách B").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();

        DeliveryReportRequest request = DeliveryReportRequest.builder()
                .reportDate(LocalDate.now())
                .customerId(customerId)
                .inventoryId(inventoryId)
                .quantity(3)
                .unitPrice(100_000.0)
                .total(300_000.0)
                .paymentStatus("PAID")
                .build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.createReport(request, "shipper01");
        service.createReport(request, "shipper01");

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(inventoryService, times(2)).decreaseStock(
                eq("12kg"),
                eq(3),
                eq(InventoryTransactionType.EXPORT),
                eq(InventoryReferenceType.DELIVERY_REPORT),
                anyString(),
                keyCaptor.capture(),
                anyString(),
                eq(employee.getId()));

        String firstKey = keyCaptor.getAllValues().get(0);
        String secondKey = keyCaptor.getAllValues().get(1);
        assertNotEquals(firstKey, secondKey);
        assertTrue(firstKey.startsWith("DELIVERY_REPORT:"));
        assertTrue(secondKey.startsWith("DELIVERY_REPORT:"));
    }

    @Test
    @DisplayName("TC-P0-2: Thiếu tồn thì không tạo phiếu giao gas")
    void createReport_doesNotSaveWhenStockInsufficient() {
        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Customer customer = Customer.builder().id(customerId).name("Khách B").build();
        Inventory inventory = Inventory.builder().id(inventoryId).containerType("12kg").fullQuantity(0).build();

        DeliveryReportRequest request = DeliveryReportRequest.builder()
                .reportDate(LocalDate.now())
                .customerId(customerId)
                .inventoryId(inventoryId)
                .quantity(3)
                .unitPrice(100_000.0)
                .build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        doThrow(new BadRequestException("Không đủ tồn"))
                .when(inventoryService).decreaseStock(
                        eq("12kg"),
                        eq(3),
                        eq(InventoryTransactionType.EXPORT),
                        eq(InventoryReferenceType.DELIVERY_REPORT),
                        anyString(),
                        anyString(),
                        anyString(),
                        eq(employee.getId()));

        assertThrows(BadRequestException.class, () -> service.createReport(request, "shipper01"));
        verify(deliveryReportRepository, never()).save(any());
    }
}
