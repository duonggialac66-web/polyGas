package poly.duantn.phase1;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.CustomerOrderItemEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.InventoryTransactionRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.CylinderService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.PaymentService;
import poly.duantn.service.impl.DeliveryReportServiceImpl;
import poly.duantn.service.impl.InventoryServiceImpl;
import poly.duantn.service.impl.OrderCompletionServiceImpl;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 1 - P1-5: Luồng nghiệp vụ sinh nhật ký kho thật.
 */
@ExtendWith(MockitoExtension.class)
class InventoryLedgerFlowTest {

    @Mock private InventoryRepository inventoryRepository;
    @Mock private InventoryTransactionRepository transactionRepository;
    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private NotificationService notificationService;

    @Test
    @DisplayName("TC-P1-5: Tạo phiếu giao gas sinh 1 giao dịch kho EXPORT có before/after")
    void createDeliveryReport_writesOneLedgerEntry() {
        InventoryService inventoryService = new InventoryServiceImpl(
                inventoryRepository, transactionRepository, userRepository);
        PaymentService paymentService = org.mockito.Mockito.mock(PaymentService.class);
        CylinderService cylinderService = org.mockito.Mockito.mock(CylinderService.class);
        DeliveryReportServiceImpl service = new DeliveryReportServiceImpl(
                deliveryReportRepository, userRepository, customerRepository, inventoryRepository,
                inventoryService, paymentService, cylinderService);

        UUID customerId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User employee = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper").build();
        Customer customer = Customer.builder().id(customerId).name("Khách A").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(1).build();

        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(employee));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.findByContainerTypeWithLock("12kg")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));
        when(transactionRepository.existsByIdempotencyKey(anyString())).thenReturn(false);
        when(transactionRepository.save(any(InventoryTransaction.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(deliveryReportRepository.save(any(DeliveryReport.class))).thenAnswer(i -> i.getArgument(0));
        org.mockito.Mockito.doAnswer(invocation -> {
            poly.duantn.entity.enums.CylinderCondition condition = invocation.getArgument(4);
            Integer added = invocation.getArgument(5);
            if (condition == poly.duantn.entity.enums.CylinderCondition.GOOD && added != null) {
                inventoryService.increaseEmptyQuantity("12kg", added, "Thu vỏ test");
            }
            return null;
        }).when(cylinderService).recordReturn(
                any(), org.mockito.ArgumentMatchers.isNull(), any(), any(), any(),
                org.mockito.ArgumentMatchers.anyInt(), any(), anyString(), anyString());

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

        service.createReport(request, "shipper01");

        ArgumentCaptor<InventoryTransaction> captor = ArgumentCaptor.forClass(InventoryTransaction.class);
        verify(transactionRepository).save(captor.capture());
        InventoryTransaction tx = captor.getValue();
        assertEquals(InventoryTransactionType.EXPORT, tx.getType());
        assertEquals("OUT", tx.getDirection());
        assertEquals(3, tx.getQuantity());
        assertEquals(10, tx.getBeforeQuantity());
        assertEquals(7, tx.getAfterQuantity());
        assertEquals(InventoryReferenceType.DELIVERY_REPORT, tx.getReferenceType());
        assertTrue(tx.getIdempotencyKey().startsWith("DELIVERY_REPORT:"));
        assertNotNull(tx.getReferenceId());
        assertEquals(7, inventory.getFullQuantity());
        assertEquals(3, inventory.getEmptyQuantity());
    }

    @Test
    @DisplayName("TC-P1-5: Retry cùng idempotency key không tăng số giao dịch, không trừ tồn lần 2")
    void retrySameKey_isIdempotent() {
        InventoryService inventoryService = new InventoryServiceImpl(
                inventoryRepository, transactionRepository, userRepository);

        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("45kg").fullQuantity(10).build();
        Map<String, InventoryTransaction> ledger = new HashMap<>();

        when(inventoryRepository.findByContainerTypeWithLock("45kg")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));
        when(transactionRepository.existsByIdempotencyKey(anyString()))
                .thenAnswer(i -> ledger.containsKey(i.getArgument(0)));
        when(transactionRepository.findByIdempotencyKey(anyString()))
                .thenAnswer(i -> Optional.ofNullable(ledger.get(i.getArgument(0))));
        when(transactionRepository.save(any(InventoryTransaction.class))).thenAnswer(i -> {
            InventoryTransaction tx = i.getArgument(0);
            ledger.put(tx.getIdempotencyKey(), tx);
            return tx;
        });

        InventoryTransaction first = inventoryService.decreaseStock(
                "45kg", 4, InventoryTransactionType.EXPORT,
                InventoryReferenceType.CUSTOMER_ORDER, "ORDER-1", "ORDER_COMPLETE:1:2",
                "Giao đơn 1", null);
        InventoryTransaction second = inventoryService.decreaseStock(
                "45kg", 4, InventoryTransactionType.EXPORT,
                InventoryReferenceType.CUSTOMER_ORDER, "ORDER-1", "ORDER_COMPLETE:1:2",
                "Giao đơn 1", null);

        assertSame(first, second);
        assertEquals(6, inventory.getFullQuantity());
        assertEquals(1, ledger.size());
        verify(transactionRepository, times(1)).save(any(InventoryTransaction.class));
        verify(inventoryRepository, times(1)).save(inventory);
    }

    @Test
    @DisplayName("TC-P1-5: adjust ghi đúng before/after và lý do")
    void adjust_writesBeforeAndAfter() {
        InventoryService inventoryService = new InventoryServiceImpl(
                inventoryRepository, transactionRepository, userRepository);
        UUID userId = UUID.randomUUID();
        User actor = User.builder().id(userId).username("keeper").build();
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("12kg").fullQuantity(5).build();

        when(inventoryRepository.findByContainerTypeWithLock("12kg")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));
        when(transactionRepository.existsByIdempotencyKey(anyString())).thenReturn(false);
        when(transactionRepository.save(any(InventoryTransaction.class))).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findById(userId)).thenReturn(Optional.of(actor));

        inventoryService.adjust("12kg", 8, "Kiểm kê cuối ngày", "STOCKTAKE:1:2", userId);

        ArgumentCaptor<InventoryTransaction> captor = ArgumentCaptor.forClass(InventoryTransaction.class);
        verify(transactionRepository).save(captor.capture());
        InventoryTransaction tx = captor.getValue();
        assertEquals(InventoryTransactionType.ADJUST, tx.getType());
        assertEquals(5, tx.getBeforeQuantity());
        assertEquals(8, tx.getAfterQuantity());
        assertEquals(3, tx.getQuantity());
        assertEquals("IN", tx.getDirection());
        assertEquals("Kiểm kê cuối ngày", tx.getNote());
        assertEquals(8, inventory.getFullQuantity());
    }

    @Test
    @DisplayName("TC-P1-5: Hoàn thành đơn 2 dòng sinh 2 giao dịch kho với key khác nhau")
    void completeOrderTwoLines_writesTwoLedgerEntries() {
        InventoryService inventoryService = org.mockito.Mockito.mock(InventoryService.class);
        OrderCompletionServiceImpl service = new OrderCompletionServiceImpl(
                customerOrderRepository, inventoryRepository, deliveryReportRepository,
                userRepository, notificationService, inventoryService,
                org.mockito.Mockito.mock(PaymentService.class),
                org.mockito.Mockito.mock(CylinderService.class));

        UUID orderId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").build();
        Customer customer = Customer.builder().id(UUID.randomUUID()).name("Khách A").build();
        Inventory inv12 = Inventory.builder().id(UUID.randomUUID()).containerType("12kg").fullQuantity(10).build();
        Inventory inv45 = Inventory.builder().id(UUID.randomUUID()).containerType("45kg").fullQuantity(10).build();

        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .id(orderId).orderCode("KH-2LINE").customer(customer)
                .assignedEmployee(shipper).deliveryAddress("Số 1")
                .status(CustomerOrderStatus.DELIVERING).totalAmount(500_000.0)
                .build();
        order.getItems().add(CustomerOrderItemEntity.builder()
                .id(UUID.randomUUID()).customerOrder(order).inventory(inv12)
                .quantity(2).unitPrice(100_000.0).subtotal(200_000.0).build());
        order.getItems().add(CustomerOrderItemEntity.builder()
                .id(UUID.randomUUID()).customerOrder(order).inventory(inv45)
                .quantity(1).unitPrice(300_000.0).subtotal(300_000.0).build());

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(inventoryService.getByContainerType("12kg")).thenReturn(inv12);
        when(inventoryService.getByContainerType("45kg")).thenReturn(inv45);
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(i -> i.getArgument(0));
        when(customerOrderRepository.save(any(CustomerOrderEntity.class)))
                .thenAnswer(i -> i.getArgument(0));

        service.complete(orderId, CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.DEBT).build(), "shipper01");

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(inventoryService).decreaseStock(
                eq("12kg"), eq(2), eq(InventoryTransactionType.EXPORT),
                eq(InventoryReferenceType.CUSTOMER_ORDER), eq(orderId.toString()),
                keyCaptor.capture(), anyString(), eq(shipper.getId()));
        verify(inventoryService).decreaseStock(
                eq("45kg"), eq(1), eq(InventoryTransactionType.EXPORT),
                eq(InventoryReferenceType.CUSTOMER_ORDER), eq(orderId.toString()),
                keyCaptor.capture(), anyString(), eq(shipper.getId()));

        assertEquals(2, keyCaptor.getAllValues().size());
        assertNotEquals(keyCaptor.getAllValues().get(0), keyCaptor.getAllValues().get(1));
        assertTrue(keyCaptor.getAllValues().stream().allMatch(k -> k.startsWith("ORDER_COMPLETE:" + orderId)));
        assertEquals(CustomerOrderStatus.COMPLETED, order.getStatus());
        verify(deliveryReportRepository, times(2)).save(any(DeliveryReport.class));
    }
}
