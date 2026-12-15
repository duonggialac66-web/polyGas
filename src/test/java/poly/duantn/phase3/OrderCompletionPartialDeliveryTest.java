package poly.duantn.phase3;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.DeliveredItemRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.CustomerOrderItemEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.DeliveryResult;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.CylinderService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.PaymentService;
import poly.duantn.service.impl.OrderCompletionServiceImpl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Phase 3 - P3-6: Giao một phần, giao thất bại hoàn kho, giao bù.
 */
@ExtendWith(MockitoExtension.class)
class OrderCompletionPartialDeliveryTest {

    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notificationService;
    @Mock private InventoryService inventoryService;
    @Mock private PaymentService paymentService;
    @Mock private CylinderService cylinderService;

    @InjectMocks private OrderCompletionServiceImpl service;

    @Test
    @DisplayName("TC-P3-6: Giao 2/3 bình → PARTIALLY_DELIVERED, chỉ trừ tồn 2, thu tiền 2")
    void partialDelivery_deductsOnlyDeliveredQuantity() {
        UUID orderId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper").build();
        Inventory inventory = Inventory.builder().id(UUID.randomUUID())
                .containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 3, 100_000.0);
        UUID itemId = order.getItems().get(0).getId();

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.PAID)
                .deliveredItems(List.of(DeliveredItemRequest.builder()
                        .orderItemId(itemId).deliveredQuantity(2).build()))
                .build();

        stubHappyPath(order, shipper, inventory);

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        assertEquals(CustomerOrderStatus.PARTIALLY_DELIVERED, order.getStatus());
        assertEquals(8, inventory.getFullQuantity());
        assertNotNull(response);
        assertEquals(2, response.getQuantity());
        assertEquals(200_000.0, response.getTotal(), 0.001);
        assertEquals(DeliveryResult.PARTIALLY_DELIVERED, response.getDeliveryResult());

        verify(inventoryService).decreaseStock(
                eq("12kg"), eq(2), eq(InventoryTransactionType.EXPORT),
                eq(InventoryReferenceType.CUSTOMER_ORDER), eq(orderId.toString()),
                eq("ORDER_COMPLETE:" + orderId + ":" + inventory.getId()),
                anyString(), eq(shipper.getId()));
        verify(paymentService).recordCollection(
                eq(orderId), eq(200_000.0), eq(PaymentMethod.CASH), isNull(), anyString(),
                eq("shipper01"), startsWith("PAYMENT:ORDER:" + orderId));
    }

    @Test
    @DisplayName("TC-P3-6: Giao thất bại → FAILED, hoàn kho qua ORDER_RETURN, không tạo report")
    void failedDelivery_returnsStockAndWritesNoReport() {
        UUID orderId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper").build();
        Inventory inventory = Inventory.builder().id(UUID.randomUUID())
                .containerType("12kg").fullQuantity(10).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 2, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.DEBT)
                .deliveryResult(DeliveryResult.FAILED)
                .failureReason("Khách không có nhà")
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(i -> i.getArgument(0));

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        assertNull(response);
        assertEquals(CustomerOrderStatus.FAILED, order.getStatus());
        assertTrue(order.getNotes().contains("Khách không có nhà"));

        verify(inventoryService).decreaseStock(
                eq("12kg"), eq(2), eq(InventoryTransactionType.EXPORT), any(), eq(orderId.toString()),
                startsWith("ORDER_COMPLETE:" + orderId), anyString(), eq(shipper.getId()));
        verify(inventoryService).increaseStock(
                eq("12kg"), eq(2), eq(InventoryTransactionType.RETURN_IN),
                eq(InventoryReferenceType.CUSTOMER_ORDER), eq(orderId.toString()),
                startsWith("ORDER_RETURN:" + orderId), anyString(), eq(shipper.getId()));
        verify(deliveryReportRepository, never()).save(any());
        verify(paymentService, never()).recordCollection(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("TC-P3-6: Giao bù nốt 1 bình → COMPLETED, khóa idempotency có hậu tố R")
    void redelivery_completesOrderWithUniqueKey() {
        UUID orderId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper").build();
        Inventory inventory = Inventory.builder().id(UUID.randomUUID())
                .containerType("12kg").fullQuantity(8).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 3, 100_000.0);
        order.setStatus(CustomerOrderStatus.PARTIALLY_DELIVERED);
        UUID itemId = order.getItems().get(0).getId();

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.PAID)
                .deliveredItems(List.of(DeliveredItemRequest.builder()
                        .orderItemId(itemId).deliveredQuantity(1).build()))
                .build();

        stubHappyPath(order, shipper, inventory);
        when(deliveryReportRepository.countByCustomerOrderId(orderId)).thenReturn(1L);

        service.complete(orderId, request, "shipper01");

        assertEquals(CustomerOrderStatus.COMPLETED, order.getStatus());
        assertEquals(7, inventory.getFullQuantity());
        verify(inventoryService).decreaseStock(
                eq("12kg"), eq(1), eq(InventoryTransactionType.EXPORT), any(), eq(orderId.toString()),
                eq("ORDER_COMPLETE:" + orderId + ":" + inventory.getId() + ":R2"),
                anyString(), eq(shipper.getId()));
    }

    @Test
    @DisplayName("TC-P3-6: Giao đủ 100 bình ghi report DELIVERED và COMPLETED")
    void fullDelivery_marksCompleted() {
        UUID orderId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper").build();
        Inventory inventory = Inventory.builder().id(UUID.randomUUID())
                .containerType("45kg").fullQuantity(100).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 100, 500_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.DEBT)
                .build();

        stubHappyPath(order, shipper, inventory);

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        assertEquals(CustomerOrderStatus.COMPLETED, order.getStatus());
        assertEquals(0, inventory.getFullQuantity());
        assertEquals(DeliveryResult.DELIVERED, response.getDeliveryResult());
        assertEquals(100, response.getQuantity());
        verify(paymentService, never()).recordCollection(any(), any(), any(), any(), any(), any(), any());
    }

    private void stubHappyPath(CustomerOrderEntity order, User shipper, Inventory inventory) {
        when(customerOrderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(inventoryService.getByContainerType(inventory.getContainerType())).thenReturn(inventory);
        doAnswer(invocation -> {
            int quantity = invocation.getArgument(1);
            inventory.setFullQuantity(inventory.getFullQuantity() - quantity);
            return InventoryTransaction.builder()
                    .containerType(inventory.getContainerType())
                    .quantity(quantity)
                    .build();
        }).when(inventoryService).decreaseStock(
                eq(inventory.getContainerType()), anyInt(), any(), any(), anyString(), anyString(), anyString(), any());
        when(deliveryReportRepository.save(any(DeliveryReport.class))).thenAnswer(i -> i.getArgument(0));
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(i -> i.getArgument(0));
    }

    private CustomerOrderEntity buildOrder(UUID orderId, User shipper, Inventory inventory,
                                           int quantity, double unitPrice) {
        Customer customer = Customer.builder().id(UUID.randomUUID()).name("Khách A").build();
        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .id(orderId)
                .orderCode("KH-P3-001")
                .customer(customer)
                .assignedEmployee(shipper)
                .deliveryAddress("Số 1")
                .status(CustomerOrderStatus.DELIVERING)
                .totalAmount(quantity * unitPrice)
                .build();
        order.getItems().add(CustomerOrderItemEntity.builder()
                .id(UUID.randomUUID())
                .customerOrder(order)
                .inventory(inventory)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .subtotal(quantity * unitPrice)
                .build());
        return order;
    }
}
