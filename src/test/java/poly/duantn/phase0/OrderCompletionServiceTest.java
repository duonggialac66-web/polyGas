package poly.duantn.phase0;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.ShellReturnItem;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.CustomerOrderItemEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.CylinderService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.PaymentService;
import poly.duantn.service.impl.OrderCompletionServiceImpl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
 * Phase 0 - P0-1/P0-3/P0-6: OrderCompletionService là đường hoàn thành đơn duy nhất.
 */
@ExtendWith(MockitoExtension.class)
class OrderCompletionServiceTest {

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
    @DisplayName("TC-P0-3: Hoàn thành đơn trừ đúng tồn, cộng vỏ một lần và tạo 1 report")
    void completeOrder_deductsStockAndAppliesShellsOnce() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId)
                .containerType("12kg")
                .fullQuantity(10)
                .emptyQuantity(5)
                .build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 2, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.PAID)
                .actualReceived(200_000.0)
                .shellReturns(new ArrayList<>(List.of(ShellReturnItem.builder()
                        .inventoryId(inventoryId)
                        .quantity(2)
                        .damagedQty(1)
                        .build())))
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        stubDecrease(inventory, "12kg");
        stubCylinderReturn(inventory);

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        // P0-1/P1-3: tồn đầy chỉ bị trừ MỘT lần qua InventoryService, vỏ chỉ cộng MỘT lần
        assertEquals(8, inventory.getFullQuantity());
        assertEquals(7, inventory.getEmptyQuantity());
        assertEquals(CustomerOrderStatus.COMPLETED, order.getStatus());
        verify(inventoryService).decreaseStock(
                eq("12kg"),
                eq(2),
                eq(poly.duantn.entity.enums.InventoryTransactionType.EXPORT),
                eq(poly.duantn.entity.enums.InventoryReferenceType.CUSTOMER_ORDER),
                eq(orderId.toString()),
                eq("ORDER_COMPLETE:" + orderId + ":" + inventoryId),
                org.mockito.ArgumentMatchers.contains("KH-TEST-001"),
                eq(shipper.getId()));

        ArgumentCaptor<DeliveryReport> captor = ArgumentCaptor.forClass(DeliveryReport.class);
        verify(deliveryReportRepository, org.mockito.Mockito.times(1)).save(captor.capture());
        DeliveryReport saved = captor.getValue();
        assertEquals(2, saved.getQuantity());
        assertEquals(2, saved.getEmptyReturnedQty());
        assertEquals(1, saved.getDamagedEmptyQty());
        assertEquals(200_000.0, saved.getActualReceived(), 0.001);
        assertEquals(PaymentStatus.PAID, saved.getPaymentStatus());
        assertEquals(orderId, saved.getCustomerOrderId());
        verify(customerOrderRepository).save(order);

        assertEquals(200_000.0, response.getActualReceived(), 0.001);
    }

    @Test
    @DisplayName("TC-P0-1: Tiền bù vỏ lạ được cộng vào tiền thực thu")
    void completeOrder_addsForeignShellCompensation() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 1, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.PAID)
                .actualReceived(100_000.0)
                .shellReturns(new ArrayList<>(List.of(
                        ShellReturnItem.builder().inventoryId(inventoryId).quantity(1).build(),
                        ShellReturnItem.builder().isForeign(true).quantity(1).extraAmount(20_000.0).build()
                )))
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(inventoryRepository.findById(inventoryId)).thenReturn(Optional.of(inventory));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        stubDecrease(inventory, "12kg");
        stubCylinderReturn(inventory);

        service.complete(orderId, request, "shipper01");

        ArgumentCaptor<DeliveryReport> captor = ArgumentCaptor.forClass(DeliveryReport.class);
        verify(deliveryReportRepository).save(captor.capture());
        assertEquals(120_000.0, captor.getValue().getActualReceived(), 0.001);
        assertEquals(1, inventory.getEmptyQuantity());
    }

    @Test
    @DisplayName("Chuyển khoản lưu số tiền shipper báo, vẫn giữ trạng thái chờ đối soát")
    void completeOrder_transferStoresReportedAmountWithoutCashCollection() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 2, 100_000.0);
        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.TRANSFER)
                .actualReceived(150_000.0)
                .receiptUrl("/uploads/receipts/transfer.jpg")
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        stubDecrease(inventory, "12kg");

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        assertEquals(150_000.0, response.getActualReceived(), 0.001);
        assertEquals(PaymentStatus.TRANSFER, response.getPaymentStatus());
        assertEquals("/uploads/receipts/transfer.jpg", response.getReceiptUrl());
        assertEquals(CustomerOrderStatus.COMPLETED, order.getStatus());
        verify(paymentService, never()).recordCollection(
                any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Khách trả hỗn hợp tiền mặt + chuyển khoản + còn nợ một phần → tự tính đúng")
    void completeOrder_mixedCashTransferPartialAutoCalculates() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 3, 100_000.0);

        // Không gửi paymentStatus: backend tự tính từ cashReceived + transferReceived
        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .cashReceived(100_000.0)
                .transferReceived(150_000.0)
                .receiptUrl("/uploads/receipts/transfer.jpg")
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        stubDecrease(inventory, "12kg");

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        assertEquals(CustomerOrderStatus.COMPLETED, order.getStatus());
        assertEquals(PaymentStatus.TRANSFER, response.getPaymentStatus());
        assertEquals(300_000.0, response.getTotal(), 0.001);
        assertEquals(250_000.0, response.getActualReceived(), 0.001);
        assertEquals(100_000.0, response.getCashReceived(), 0.001);
        assertEquals(150_000.0, response.getTransferReceived(), 0.001);
        assertEquals(50_000.0, response.getRemainingDebt(), 0.001);

        ArgumentCaptor<DeliveryReport> captor = ArgumentCaptor.forClass(DeliveryReport.class);
        verify(deliveryReportRepository).save(captor.capture());
        DeliveryReport saved = captor.getValue();
        assertEquals(100_000.0, saved.getCashReceived(), 0.001);
        assertEquals(150_000.0, saved.getTransferReceived(), 0.001);
        assertEquals(250_000.0, saved.getActualReceived(), 0.001);
        assertEquals(PaymentStatus.TRANSFER, saved.getPaymentStatus());

        // Chỉ phần tiền mặt vào sổ COD; phần chuyển khoản chờ admin đối soát
        verify(paymentService).recordCollection(
                eq(orderId), eq(100_000.0), eq(PaymentMethod.CASH), isNull(), anyString(),
                eq("shipper01"), startsWith("PAYMENT:ORDER:" + orderId));
    }

    @Test
    @DisplayName("Khách trả tiền mặt một phần + chuyển khoản đủ phần còn lại → đã thu đủ, vẫn chờ đối soát CK")
    void completeOrder_mixedCashTransferFull_hasNoRemainingDebt() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 2, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .cashReceived(50_000.0)
                .transferReceived(150_000.0)
                .receiptUrl("/uploads/receipts/transfer.jpg")
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        stubDecrease(inventory, "12kg");

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        assertEquals(PaymentStatus.TRANSFER, response.getPaymentStatus());
        assertEquals(200_000.0, response.getActualReceived(), 0.001);
        assertEquals(50_000.0, response.getCashReceived(), 0.001);
        assertEquals(150_000.0, response.getTransferReceived(), 0.001);
        assertEquals(0.0, response.getRemainingDebt(), 0.001);
        verify(paymentService).recordCollection(
                eq(orderId), eq(50_000.0), eq(PaymentMethod.CASH), isNull(), anyString(),
                eq("shipper01"), startsWith("PAYMENT:ORDER:" + orderId));
    }

    @Test
    @DisplayName("Chỉ trả tiền mặt một phần → tự chuyển DEBT, phần còn lại vào sổ nợ")
    void completeOrder_cashPartialSplit_autoDebt() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 3, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .cashReceived(120_000.0)
                .transferReceived(0.0)
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(deliveryReportRepository.save(any(DeliveryReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        stubDecrease(inventory, "12kg");

        DeliveryReportResponse response = service.complete(orderId, request, "shipper01");

        assertEquals(PaymentStatus.DEBT, response.getPaymentStatus());
        assertEquals(120_000.0, response.getActualReceived(), 0.001);
        assertEquals(120_000.0, response.getCashReceived(), 0.001);
        assertEquals(0.0, response.getTransferReceived(), 0.001);
        assertEquals(180_000.0, response.getRemainingDebt(), 0.001);
        verify(paymentService).recordCollection(
                eq(orderId), eq(120_000.0), eq(PaymentMethod.CASH), isNull(), anyString(),
                eq("shipper01"), startsWith("PAYMENT:ORDER:" + orderId));
    }

    @Test
    @DisplayName("Chuyển khoản một phần nhưng thiếu biên lai → chặn hoàn thành")
    void completeOrder_transferSplitWithoutReceipt_isRejected() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 2, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .cashReceived(50_000.0)
                .transferReceived(50_000.0)
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.complete(orderId, request, "shipper01"));
        assertTrue(ex.getMessage().contains("biên lai"));
        verify(deliveryReportRepository, never()).save(any());
    }

    @Test
    @DisplayName("Tổng tiền mặt + chuyển khoản vượt quá thành tiền → chặn hoàn thành")
    void completeOrder_paymentsExceedOrderTotal_isRejected() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(10).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 3, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .cashReceived(250_000.0)
                .transferReceived(100_000.0)
                .receiptUrl("/uploads/receipts/transfer.jpg")
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.complete(orderId, request, "shipper01"));
        assertTrue(ex.getMessage().contains("không được lớn hơn"));
        verify(deliveryReportRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P0-6: Thiếu tồn bình đầy phải chặn hoàn thành, không ghi report")
    void completeOrder_throwsWhenNotEnoughStock() {
        UUID orderId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder()
                .id(inventoryId).containerType("12kg").fullQuantity(1).emptyQuantity(0).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 2, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.PAID)
                .actualReceived(200_000.0)
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        doThrow(new BadRequestException("Số lượng bình '12kg' trong kho không đủ để giao"))
                .when(inventoryService).decreaseStock(
                        eq("12kg"), eq(2), any(), any(), anyString(), anyString(), anyString(), eq(shipper.getId()));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.complete(orderId, request, "shipper01"));

        assertTrue(ex.getMessage().contains("không đủ"));
        verify(deliveryReportRepository, never()).save(any());
        assertEquals(CustomerOrderStatus.DELIVERING, order.getStatus());
    }

    @Test
    @DisplayName("TC-P0-3: Chỉ shipper được phân công mới được hoàn thành đơn")
    void completeOrder_rejectsOtherShipper() {
        UUID orderId = UUID.randomUUID();
        User assigned = User.builder().id(UUID.randomUUID()).username("assigned").name("Assigned").build();
        User other = User.builder().id(UUID.randomUUID()).username("other").name("Other").build();
        Inventory inventory = Inventory.builder().id(UUID.randomUUID()).containerType("12kg").build();
        CustomerOrderEntity order = buildOrder(orderId, assigned, inventory, 1, 100_000.0);

        CompleteOrderRequest request = CompleteOrderRequest.builder()
                .paymentStatus(PaymentStatus.PAID)
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("other")).thenReturn(Optional.of(other));

        assertThrows(BadRequestException.class, () -> service.complete(orderId, request, "other"));
        verify(deliveryReportRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P0-3: Không thể hoàn thành đơn chưa ở trạng thái Đang giao")
    void completeOrder_rejectsWrongStatus() {
        UUID orderId = UUID.randomUUID();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper 01").build();
        Inventory inventory = Inventory.builder().id(UUID.randomUUID()).containerType("12kg").fullQuantity(5).build();
        CustomerOrderEntity order = buildOrder(orderId, shipper, inventory, 1, 100_000.0);
        order.setStatus(CustomerOrderStatus.ASSIGNED);

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class, () -> service.complete(
                orderId,
                CompleteOrderRequest.builder().paymentStatus(PaymentStatus.PAID).build(),
                "shipper01"));
        verify(customerOrderRepository, never()).save(any());
    }

    private void stubDecrease(Inventory inventory, String containerType) {
        when(inventoryService.getByContainerType(containerType)).thenReturn(inventory);
        doAnswer(invocation -> {
            int quantity = invocation.getArgument(1);
            inventory.setFullQuantity(inventory.getFullQuantity() - quantity);
            return InventoryTransaction.builder()
                    .containerType(containerType)
                    .quantity(quantity)
                    .build();
        }).when(inventoryService).decreaseStock(
                eq(containerType), anyInt(), any(), any(), anyString(), anyString(), anyString(), any());
    }

    private void stubCylinderReturn(Inventory inventory) {
        doAnswer(invocation -> {
            CylinderCondition condition = invocation.getArgument(4);
            int quantity = invocation.getArgument(5);
            if (condition == CylinderCondition.GOOD) {
                inventory.setEmptyQuantity(inventory.getEmptyQuantity() + quantity);
            }
            return null;
        }).when(cylinderService).recordReturn(
                any(), any(), any(), any(), any(), anyInt(), any(), any(), any());
    }

    private CustomerOrderEntity buildOrder(UUID orderId, User shipper, Inventory inventory,
                                           int quantity, double unitPrice) {
        Customer customer = Customer.builder().id(UUID.randomUUID()).name("Khách A").build();
        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .id(orderId)
                .orderCode("KH-TEST-001")
                .customer(customer)
                .assignedEmployee(shipper)
                .deliveryAddress("Số 1")
                .status(CustomerOrderStatus.DELIVERING)
                .totalAmount(quantity * unitPrice)
                .build();
        CustomerOrderItemEntity item = CustomerOrderItemEntity.builder()
                .customerOrder(order)
                .inventory(inventory)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .subtotal(quantity * unitPrice)
                .build();
        order.getItems().add(item);
        return order;
    }
}
