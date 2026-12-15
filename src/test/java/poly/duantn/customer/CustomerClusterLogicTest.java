package poly.duantn.customer;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import poly.duantn.dto.*;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.CustomerTier;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.*;
import poly.duantn.security.JwtUtil;
import poly.duantn.service.DataScopeService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.impl.CustomerOrderServiceImpl;
import poly.duantn.service.impl.CustomerRegistrationServiceImpl;
import poly.duantn.service.impl.PublicCatalogServiceImpl;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Bộ Test Cases kiểm thử toàn diện cụm Khách hàng đặt gas theo luồng báo giá
 */
@ExtendWith(MockitoExtension.class)
public class CustomerClusterLogicTest {

    private static Validator validator;

    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private DeliveryReportRepository deliveryReportRepository;
    @Mock private NotificationService notificationService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private DataScopeService dataScopeService;

    @InjectMocks private CustomerRegistrationServiceImpl registrationService;
    @InjectMocks private CustomerOrderServiceImpl customerOrderService;
    @InjectMocks private PublicCatalogServiceImpl publicCatalogService;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("TC-ENUM-01: CustomerTier chuẩn hóa LE/SI và chặn giá trị sai")
    void testCustomerTierEnum() {
        assertEquals(CustomerTier.LE, CustomerTier.fromValue(null));
        assertEquals(CustomerTier.LE, CustomerTier.fromValue("   "));
        assertEquals(CustomerTier.LE, CustomerTier.fromValue("le"));
        assertEquals(CustomerTier.SI, CustomerTier.fromValue("si"));
        assertThrows(IllegalArgumentException.class, () -> CustomerTier.fromValue("VIP"));
    }

    @Test
    @DisplayName("TC-ENUM-02: CustomerOrderStatus kiểm tra trạng thái kết thúc chính xác")
    void testCustomerOrderStatusTerminal() {
        assertFalse(CustomerOrderStatus.QUOTE_REQUESTED.isTerminal());
        assertFalse(CustomerOrderStatus.QUOTED.isTerminal());
        assertFalse(CustomerOrderStatus.PENDING.isTerminal());
        assertFalse(CustomerOrderStatus.ASSIGNED.isTerminal());
        assertFalse(CustomerOrderStatus.DELIVERING.isTerminal());
        assertTrue(CustomerOrderStatus.COMPLETED.isTerminal());
        assertTrue(CustomerOrderStatus.CANCELLED.isTerminal());
        assertTrue(CustomerOrderStatus.REJECTED.isTerminal());
    }

    @Test
    @DisplayName("TC-ENUM-03: Luồng chuyển trạng thái báo giá hợp lệ")
    void testQuoteFlowTransitions() {
        assertTrue(CustomerOrderStatus.QUOTE_REQUESTED.canTransitionTo(CustomerOrderStatus.QUOTED));
        assertTrue(CustomerOrderStatus.QUOTE_REQUESTED.canTransitionTo(CustomerOrderStatus.CANCELLED));
        assertFalse(CustomerOrderStatus.QUOTE_REQUESTED.canTransitionTo(CustomerOrderStatus.COMPLETED));

        assertTrue(CustomerOrderStatus.QUOTED.canTransitionTo(CustomerOrderStatus.PENDING));
        assertTrue(CustomerOrderStatus.QUOTED.canTransitionTo(CustomerOrderStatus.REJECTED));
        assertFalse(CustomerOrderStatus.QUOTED.canTransitionTo(CustomerOrderStatus.ASSIGNED));

        assertTrue(CustomerOrderStatus.PENDING.canTransitionTo(CustomerOrderStatus.ASSIGNED));
    }

    @Test
    @DisplayName("TC-DTO-01: Bắt lỗi DTO đăng ký khách hàng và đơn đặt hàng")
    void testDtoValidations() {
        CustomerRegisterRequest invalidReg = CustomerRegisterRequest.builder()
                .username("ab")
                .password("123")
                .name("A")
                .phone("12345")
                .address("")
                .customerTier("VIP")
                .build();
        Set<ConstraintViolation<CustomerRegisterRequest>> regViolations = validator.validate(invalidReg);
        assertFalse(regViolations.isEmpty());
        assertTrue(regViolations.size() >= 5);

        CustomerOrderRequest invalidOrder = CustomerOrderRequest.builder()
                .deliveryAddress("abc")
                .items(Collections.emptyList())
                .build();
        assertEquals(2, validator.validate(invalidOrder).size());
    }

    @Test
    @DisplayName("TC-REG-01: Đăng ký khách hàng mới gán Role.CUSTOMER và trả về JWT token")
    void testRegisterNewCustomer() {
        CustomerRegisterRequest req = CustomerRegisterRequest.builder()
                .username("khach01")
                .password("123456")
                .name("Quán Phở Hùng")
                .phone("0908123456")
                .address("45 Nguyễn Huệ, Quận 1, TP.HCM")
                .customerTier("SI")
                .build();

        when(userRepository.existsByUsername("khach01")).thenReturn(false);
        when(customerRepository.findAllByPhone("0908123456")).thenReturn(Collections.emptyList());
        when(customerRepository.existsByNameHash(anyString())).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("$2a$encoded");
        when(jwtUtil.generateToken(anyMap(), eq("khach01"))).thenReturn("jwt-token");
        when(jwtUtil.getExpirationMs()).thenReturn(86400000L);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        CustomerRegisterResponse res = registrationService.registerCustomer(req);
        assertEquals("jwt-token", res.getToken());
        assertEquals(Role.CUSTOMER, res.getUser().getRole());
        assertEquals(UserStatus.ACTIVE, res.getUser().getStatus());
        assertEquals("SI", res.getCustomer().getCustomerTier());
    }

    @Test
    @DisplayName("TC-REG-02: Đăng ký liên kết an toàn khi danh bạ cũ có nhiều bản ghi trùng SĐT")
    void testRegisterLinksExistingOfflineCustomer() {
        CustomerRegisterRequest req = CustomerRegisterRequest.builder()
                .username("khach02")
                .password("123456")
                .name("Quán Cơm Tấm")
                .phone("0912345678")
                .address("12 Lê Lợi, Q1")
                .customerTier("SI")
                .build();

        Customer offlineCustomer1 = Customer.builder()
                .id(UUID.randomUUID())
                .name("Khách cũ 1")
                .phone("0912345678")
                .owedEmptyQty(3)
                .user(null)
                .build();
        Customer offlineCustomer2 = Customer.builder()
                .id(UUID.randomUUID())
                .name("Khách cũ 2")
                .phone("0912345678")
                .owedEmptyQty(0)
                .user(null)
                .build();

        when(userRepository.existsByUsername("khach02")).thenReturn(false);
        when(customerRepository.findAllByPhone("0912345678")).thenReturn(List.of(offlineCustomer1, offlineCustomer2));
        when(passwordEncoder.encode("123456")).thenReturn("$2a$encoded");
        when(jwtUtil.generateToken(anyMap(), eq("khach02"))).thenReturn("jwt-token");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        CustomerRegisterResponse res = registrationService.registerCustomer(req);
        assertEquals(offlineCustomer1.getId(), res.getCustomer().getId());
        assertEquals(3, res.getCustomer().getOwedEmptyQty());

        offlineCustomer2.setUser(User.builder().id(UUID.randomUUID()).username("existing").build());
        assertThrows(BadRequestException.class, () -> registrationService.registerCustomer(req));
    }

    @Test
    @DisplayName("TC-ORD-01: Khách đặt hàng tạo đơn QUOTE_REQUESTED với unitPrice = 0")
    void testCreateOrderQuoteRequestedWithZeroPrice() {
        UUID custId = UUID.randomUUID();
        UUID inv1Id = UUID.randomUUID();
        UUID inv2Id = UUID.randomUUID();

        Customer customer = Customer.builder().id(custId).name("Quán Cô Ba").customerTier("SI").build();
        Inventory inv1 = Inventory.builder().id(inv1Id).containerType("Bình 12kg Xám").fullQuantity(50).defaultMinPrice(380000.0).build();
        Inventory inv2 = Inventory.builder().id(inv2Id).containerType("Bình 45kg").fullQuantity(20).defaultMinPrice(1350000.0).build();

        when(customerRepository.findByUserUsername("customer01")).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inv1Id)).thenReturn(Optional.of(inv1));
        when(inventoryRepository.findById(inv2Id)).thenReturn(Optional.of(inv2));
        when(customerOrderRepository.existsByOrderCode(anyString())).thenReturn(false);
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(inv -> {
            CustomerOrderEntity o = inv.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        CustomerOrderRequest req = CustomerOrderRequest.builder()
                .deliveryAddress("123 Lê Lợi, Q1")
                .items(List.of(
                        CustomerOrderItemRequest.builder().inventoryId(inv1Id).quantity(2).build(),
                        CustomerOrderItemRequest.builder().inventoryId(inv2Id).quantity(1).build()
                ))
                .build();

        CustomerOrderResponse res = customerOrderService.createOrder(req, "customer01", false);
        assertEquals(CustomerOrderStatus.QUOTE_REQUESTED, res.getStatus());
        assertEquals(0.0, res.getTotalAmount());
        assertEquals(2, res.getItems().size());
        assertEquals(0.0, res.getItems().get(0).getUnitPrice());
    }

    @Test
    @DisplayName("TC-ORD-02: Admin báo giá → đơn chuyển sang QUOTED với giá đúng")
    void testAdminSubmitQuote() {
        UUID orderId = UUID.randomUUID();
        UUID inv1Id = UUID.randomUUID();
        UUID inv2Id = UUID.randomUUID();

        Customer customer = Customer.builder().id(UUID.randomUUID()).name("Quán Cô Ba").build();
        Inventory inv1 = Inventory.builder().id(inv1Id).containerType("Bình 12kg Xám").build();
        Inventory inv2 = Inventory.builder().id(inv2Id).containerType("Bình 45kg").build();

        CustomerOrderItemEntity item1 = CustomerOrderItemEntity.builder().inventory(inv1).quantity(2).unitPrice(0.0).subtotal(0.0).build();
        CustomerOrderItemEntity item2 = CustomerOrderItemEntity.builder().inventory(inv2).quantity(1).unitPrice(0.0).subtotal(0.0).build();

        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .id(orderId).orderCode("ORD-001").customer(customer)
                .deliveryAddress("123 Lê Lợi").status(CustomerOrderStatus.QUOTE_REQUESTED)
                .build();
        order.addItem(item1);
        order.addItem(item2);

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        QuoteRequest quoteReq = QuoteRequest.builder()
                .items(List.of(
                        QuoteItemRequest.builder().inventoryId(inv1Id).unitPrice(350000.0).build(),
                        QuoteItemRequest.builder().inventoryId(inv2Id).unitPrice(1300000.0).build()
                ))
                .build();

        CustomerOrderResponse res = customerOrderService.submitQuote(orderId, quoteReq);
        assertEquals(CustomerOrderStatus.QUOTED, res.getStatus());
        assertEquals(2000000.0, res.getTotalAmount());
    }

    @Test
    @DisplayName("TC-ORD-03: Khách xác nhận báo giá → PENDING, từ chối → REJECTED")
    void testCustomerConfirmOrRejectQuote() {
        UUID orderId = UUID.randomUUID();
        UUID custId = UUID.randomUUID();
        Customer customer = Customer.builder().id(custId).name("Quán A").build();
        Inventory inv = Inventory.builder().id(UUID.randomUUID()).containerType("Bình 12kg Xám").fullQuantity(50).build();

        // Test confirm
        CustomerOrderEntity quotedOrder = CustomerOrderEntity.builder()
                .id(orderId).orderCode("ORD-010").customer(customer)
                .deliveryAddress("10 Võ Văn Tần").status(CustomerOrderStatus.QUOTED)
                .build();
        CustomerOrderItemEntity item = CustomerOrderItemEntity.builder().inventory(inv).quantity(2).unitPrice(350000.0).subtotal(700000.0).build();
        quotedOrder.addItem(item);
        quotedOrder.recalculateTotalAmount();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(quotedOrder));
        when(customerRepository.findByUserUsername("customer01")).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inv.getId())).thenReturn(Optional.of(inv));
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(i -> i.getArgument(0));

        CustomerOrderResponse confirmed = customerOrderService.confirmOrRejectQuote(orderId, "customer01", true);
        assertEquals(CustomerOrderStatus.PENDING, confirmed.getStatus());

        // Test reject
        quotedOrder.setStatus(CustomerOrderStatus.QUOTED);
        CustomerOrderResponse rejected = customerOrderService.confirmOrRejectQuote(orderId, "customer01", false);
        assertEquals(CustomerOrderStatus.REJECTED, rejected.getStatus());
    }

    @Test
    @DisplayName("TC-ORD-04: Chặn chuyển nhảy cóc QUOTE_REQUESTED → COMPLETED")
    void testBlockStateSkipping() {
        UUID orderId = UUID.randomUUID();
        CustomerOrderEntity quoteOrder = CustomerOrderEntity.builder()
                .id(orderId).orderCode("ORD-020").status(CustomerOrderStatus.QUOTE_REQUESTED).build();
        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(quoteOrder));

        assertThrows(BadRequestException.class, () -> customerOrderService.updateOrderStatus(
                orderId,
                CustomerOrderStatusRequest.builder().status(CustomerOrderStatus.COMPLETED).build()
        ));
    }

    @Test
    @DisplayName("TC-ORD-05: Hủy đơn bắt buộc nhập lý do và không thể đổi trạng thái đơn đã hoàn thành")
    void testUpdateOrderStatusValidation() {
        UUID orderId = UUID.randomUUID();
        CustomerOrderEntity completedOrder = CustomerOrderEntity.builder()
                .id(orderId).orderCode("ORD-001").status(CustomerOrderStatus.COMPLETED).build();
        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(completedOrder));

        assertThrows(BadRequestException.class, () -> customerOrderService.updateOrderStatus(
                orderId,
                CustomerOrderStatusRequest.builder().status(CustomerOrderStatus.PENDING).build()
        ));

        CustomerOrderEntity pendingOrder = CustomerOrderEntity.builder()
                .id(orderId).orderCode("ORD-002").status(CustomerOrderStatus.PENDING).build();
        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(pendingOrder));

        assertThrows(BadRequestException.class, () -> customerOrderService.updateOrderStatus(
                orderId,
                CustomerOrderStatusRequest.builder().status(CustomerOrderStatus.CANCELLED).cancelReason("  ").build()
        ));
    }

    @Test
    @DisplayName("TC-CAT-01: PublicCatalogService trả về catalog không có giá riêng")
    void testPublicCatalogServiceNoCustomPrices() {
        UUID inv1Id = UUID.randomUUID();
        UUID inv2Id = UUID.randomUUID();

        Inventory inv1 = Inventory.builder().id(inv1Id).containerType("Bình 12kg Xám").fullQuantity(50).defaultMinPrice(380000.0).build();
        Inventory inv2 = Inventory.builder().id(inv2Id).containerType("Bình 45kg").fullQuantity(0).defaultMinPrice(1350000.0).build();

        when(inventoryRepository.findAll()).thenReturn(List.of(inv1, inv2));

        List<PublicCatalogItemResponse> items = publicCatalogService.getPublicCatalog(null, "customer01");
        assertEquals(2, items.size());
        assertNull(items.get(0).getCustomerPrice());
        assertTrue(items.get(0).getInStock());
        assertNull(items.get(1).getCustomerPrice());
        assertFalse(items.get(1).getInStock());
    }
}
