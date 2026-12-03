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
import poly.duantn.service.impl.CustomerOrderServiceImpl;
import poly.duantn.service.impl.CustomerPriceServiceImpl;
import poly.duantn.service.impl.CustomerRegistrationServiceImpl;
import poly.duantn.service.impl.PublicCatalogServiceImpl;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Bộ Test Cases kiểm thử toàn diện cụm Khách hàng đặt gas & Giá riêng (feat/p1-customer-nhatanh)
 */
@ExtendWith(MockitoExtension.class)
public class CustomerClusterLogicTest {

    private static Validator validator;

    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private CustomerPriceRepository customerPriceRepository;
    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;

    @InjectMocks private CustomerRegistrationServiceImpl registrationService;
    @InjectMocks private CustomerPriceServiceImpl customerPriceService;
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
        assertFalse(CustomerOrderStatus.PENDING.isTerminal());
        assertFalse(CustomerOrderStatus.CONFIRMED.isTerminal());
        assertFalse(CustomerOrderStatus.ASSIGNED.isTerminal());
        assertFalse(CustomerOrderStatus.DELIVERING.isTerminal());
        assertTrue(CustomerOrderStatus.COMPLETED.isTerminal());
        assertTrue(CustomerOrderStatus.CANCELLED.isTerminal());
    }

    @Test
    @DisplayName("TC-DTO-01: Bắt lỗi DTO đăng ký khách hàng, giá riêng và đơn đặt hàng")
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

        CustomerPriceRequest invalidPrice = CustomerPriceRequest.builder()
                .customerId(null)
                .inventoryId(null)
                .currentPrice(-1000.0)
                .build();
        assertEquals(3, validator.validate(invalidPrice).size());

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
    @DisplayName("TC-REG-02: Đăng ký liên kết an toàn khi danh bạ cũ có nhiều bản ghi trùng SĐT (không ném 500)")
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

        // Nếu trong danh sách trùng SĐT có ít nhất 1 hồ sơ đã liên kết User -> phải báo lỗi BadRequest
        offlineCustomer2.setUser(User.builder().id(UUID.randomUUID()).username("existing").build());
        assertThrows(BadRequestException.class, () -> registrationService.registerCustomer(req));
    }

    @Test
    @DisplayName("TC-PRC-01: Cập nhật CustomerPrice lưu lại previousPrice và chặn trùng khi tạo mới")
    void testCustomerPriceCreateAndUpdateHistory() {
        UUID custId = UUID.randomUUID();
        UUID invId = UUID.randomUUID();
        UUID priceId = UUID.randomUUID();

        Customer customer = Customer.builder().id(custId).name("Đại lý A").customerTier("SI").build();
        Inventory inventory = Inventory.builder().id(invId).containerType("Bình 12kg Xám").defaultMinPrice(380000.0).build();
        CustomerPriceEntity existing = CustomerPriceEntity.builder()
                .id(priceId)
                .customer(customer)
                .inventory(inventory)
                .currentPrice(360000.0)
                .previousPrice(null)
                .build();

        when(customerRepository.findById(custId)).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(invId)).thenReturn(Optional.of(inventory));
        when(customerPriceRepository.existsByCustomerIdAndInventoryId(custId, invId)).thenReturn(true);

        CustomerPriceRequest dupReq = CustomerPriceRequest.builder()
                .customerId(custId).inventoryId(invId).currentPrice(350000.0).build();
        assertThrows(BadRequestException.class, () -> customerPriceService.createCustomerPrice(dupReq));

        when(customerPriceRepository.findById(priceId)).thenReturn(Optional.of(existing));
        when(customerPriceRepository.save(any(CustomerPriceEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        CustomerPriceResponse updated = customerPriceService.updateCustomerPrice(priceId, dupReq);
        assertEquals(350000.0, updated.getCurrentPrice());
        assertEquals(360000.0, updated.getPreviousPrice());
    }

    @Test
    @DisplayName("TC-ORD-01: Khách đặt hàng áp dụng giá riêng và chống sửa giá phía client")
    void testCreateOrderAppliesCustomerPriceAndPreventsTampering() {
        UUID custId = UUID.randomUUID();
        UUID inv1Id = UUID.randomUUID();
        UUID inv2Id = UUID.randomUUID();

        Customer customer = Customer.builder().id(custId).name("Quán Cô Ba").customerTier("SI").build();
        Inventory inv1 = Inventory.builder().id(inv1Id).containerType("Bình 12kg Xám").fullQuantity(50).defaultMinPrice(380000.0).build();
        Inventory inv2 = Inventory.builder().id(inv2Id).containerType("Bình 45kg").fullQuantity(20).defaultMinPrice(1350000.0).build();
        CustomerPriceEntity customPrice1 = CustomerPriceEntity.builder().customer(customer).inventory(inv1).currentPrice(340000.0).build();

        when(customerRepository.findByUserUsername("customer01")).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(inv1Id)).thenReturn(Optional.of(inv1));
        when(inventoryRepository.findById(inv2Id)).thenReturn(Optional.of(inv2));
        when(customerPriceRepository.findByCustomerIdAndInventoryId(custId, inv1Id)).thenReturn(Optional.of(customPrice1));
        when(customerPriceRepository.findByCustomerIdAndInventoryId(custId, inv2Id)).thenReturn(Optional.empty());
        when(customerOrderRepository.existsByOrderCode(anyString())).thenReturn(false);
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(inv -> {
            CustomerOrderEntity o = inv.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        // Khách cố tình truyền unitPrice = 1.0đ -> server phải bỏ qua và lấy 340,000đ & 1,350,000đ
        CustomerOrderRequest req = CustomerOrderRequest.builder()
                .deliveryAddress("123 Lê Lợi, Q1")
                .items(List.of(
                        CustomerOrderItemRequest.builder().inventoryId(inv1Id).quantity(2).unitPrice(1.0).build(),
                        CustomerOrderItemRequest.builder().inventoryId(inv2Id).quantity(1).unitPrice(1.0).build()
                ))
                .build();

        CustomerOrderResponse res = customerOrderService.createOrder(req, "customer01", false);
        assertEquals(2030000.0, res.getTotalAmount());
        assertEquals(CustomerOrderStatus.PENDING, res.getStatus());
        assertEquals(2, res.getItems().size());
    }

    @Test
    @DisplayName("TC-ORD-02: Cộng dồn số lượng các dòng trùng inventoryId để chặn vượt tồn kho")
    void testCreateOrderAggregatesDuplicateItemsForStockCheck() {
        UUID custId = UUID.randomUUID();
        UUID invId = UUID.randomUUID();
        Customer customer = Customer.builder().id(custId).name("Khách B").build();
        Inventory inv = Inventory.builder().id(invId).containerType("Bình 12kg Đỏ").fullQuantity(5).defaultMinPrice(390000.0).build();

        when(customerRepository.findByUserUsername("custb")).thenReturn(Optional.of(customer));
        when(inventoryRepository.findById(invId)).thenReturn(Optional.of(inv));

        CustomerOrderRequest req = CustomerOrderRequest.builder()
                .deliveryAddress("99 Hai Bà Trưng")
                .items(List.of(
                        CustomerOrderItemRequest.builder().inventoryId(invId).quantity(3).build(),
                        CustomerOrderItemRequest.builder().inventoryId(invId).quantity(4).build()
                ))
                .build();

        assertThrows(BadRequestException.class, () -> customerOrderService.createOrder(req, "custb", false));
    }

    @Test
    @DisplayName("TC-ORD-03: Hủy đơn bắt buộc nhập lý do và không thể đổi trạng thái đơn đã hoàn thành")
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
    @DisplayName("TC-ORD-04: Chặn phân công shipper sai vai trò (CUSTOMER) hoặc tài khoản INACTIVE")
    void testRejectAssigningInvalidStaffRoleOrInactiveUser() {
        UUID custId = UUID.randomUUID();
        UUID invId = UUID.randomUUID();
        UUID badRoleUserId = UUID.randomUUID();
        UUID inactiveEmpId = UUID.randomUUID();

        Customer customer = Customer.builder().id(custId).name("Khách C").build();
        User customerRoleUser = User.builder().id(badRoleUserId).role(Role.CUSTOMER).status(UserStatus.ACTIVE).build();
        User inactiveEmployee = User.builder().id(inactiveEmpId).role(Role.EMPLOYEE).status(UserStatus.INACTIVE).build();

        when(customerRepository.findById(custId)).thenReturn(Optional.of(customer));
        when(userRepository.findById(badRoleUserId)).thenReturn(Optional.of(customerRoleUser));
        when(userRepository.findById(inactiveEmpId)).thenReturn(Optional.of(inactiveEmployee));

        CustomerOrderRequest badRoleReq = CustomerOrderRequest.builder()
                .customerId(custId)
                .assignedEmployeeId(badRoleUserId)
                .deliveryAddress("123 Nguyễn Trãi")
                .items(List.of(CustomerOrderItemRequest.builder().inventoryId(invId).quantity(1).build()))
                .build();
        assertThrows(BadRequestException.class, () -> customerOrderService.createOrder(badRoleReq, "admin", true));

        CustomerOrderRequest inactiveReq = CustomerOrderRequest.builder()
                .customerId(custId)
                .assignedEmployeeId(inactiveEmpId)
                .deliveryAddress("123 Nguyễn Trãi")
                .items(List.of(CustomerOrderItemRequest.builder().inventoryId(invId).quantity(1).build()))
                .build();
        assertThrows(BadRequestException.class, () -> customerOrderService.createOrder(inactiveReq, "admin", true));
    }

    @Test
    @DisplayName("TC-ORD-05: updateOrder gán shipper tự động chuyển status sang ASSIGNED & chặn chuyển nhảy cóc")
    void testUpdateOrderSyncsStatusAndBlocksStateSkipping() {
        UUID orderId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        Customer customer = Customer.builder().id(UUID.randomUUID()).name("Khách D").build();
        User activeShipper = User.builder().id(empId).name("Shipper A").role(Role.EMPLOYEE).status(UserStatus.ACTIVE).build();

        CustomerOrderEntity pendingOrder = CustomerOrderEntity.builder()
                .id(orderId)
                .orderCode("ORD-100")
                .customer(customer)
                .deliveryAddress("10 Võ Văn Tần")
                .status(CustomerOrderStatus.PENDING)
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(pendingOrder));
        when(userRepository.findById(empId)).thenReturn(Optional.of(activeShipper));
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // Chuyển nhảy cóc PENDING -> COMPLETED phải bị chặn
        assertThrows(BadRequestException.class, () -> customerOrderService.updateOrderStatus(
                orderId,
                CustomerOrderStatusRequest.builder().status(CustomerOrderStatus.COMPLETED).build()
        ));

        // Hủy đơn không được gán assignedEmployeeId vào đơn đã hủy
        CustomerOrderResponse cancelled = customerOrderService.updateOrderStatus(
                orderId,
                CustomerOrderStatusRequest.builder()
                        .status(CustomerOrderStatus.CANCELLED)
                        .cancelReason("Khách đổi ý")
                        .assignedEmployeeId(empId)
                        .build()
        );
        assertEquals(CustomerOrderStatus.CANCELLED, cancelled.getStatus());
        assertNull(cancelled.getAssignedEmployeeId());

        // updateOrder trên đơn CONFIRMED khi gán shipper -> tự động chuyển sang ASSIGNED
        pendingOrder.setStatus(CustomerOrderStatus.CONFIRMED);
        CustomerOrderRequest updateReq = CustomerOrderRequest.builder()
                .deliveryAddress("15 Võ Văn Tần")
                .assignedEmployeeId(empId)
                .items(Collections.emptyList())
                .build();
        CustomerOrderResponse updated = customerOrderService.updateOrder(orderId, updateReq, "admin", true);
        assertEquals(CustomerOrderStatus.ASSIGNED, updated.getStatus());
        assertEquals(empId, updated.getAssignedEmployeeId());
    }

    @Test
    @DisplayName("TC-CAT-01: PublicCatalogService xử lý an toàn trong @Transactional và áp dụng giá riêng")
    void testPublicCatalogServiceResolvesCustomPrices() {
        UUID inv1Id = UUID.randomUUID();
        UUID inv2Id = UUID.randomUUID();
        UUID custId = UUID.randomUUID();

        Customer customer = Customer.builder().id(custId).name("Quán Cô Ba").build();
        Inventory inv1 = Inventory.builder().id(inv1Id).containerType("Bình 12kg Xám").fullQuantity(50).defaultMinPrice(380000.0).build();
        Inventory inv2 = Inventory.builder().id(inv2Id).containerType("Bình 45kg").fullQuantity(0).defaultMinPrice(1350000.0).build();
        CustomerPriceEntity custom1 = CustomerPriceEntity.builder().customer(customer).inventory(inv1).currentPrice(340000.0).build();

        when(inventoryRepository.findAll()).thenReturn(List.of(inv1, inv2));
        when(customerRepository.findByUserUsername("customer01")).thenReturn(Optional.of(customer));
        when(customerPriceRepository.findByCustomerId(custId)).thenReturn(List.of(custom1));

        List<PublicCatalogItemResponse> items = publicCatalogService.getPublicCatalog(null, "customer01");
        assertEquals(2, items.size());
        assertEquals(340000.0, items.get(0).getEffectivePrice());
        assertEquals(340000.0, items.get(0).getCustomerPrice());
        assertTrue(items.get(0).getInStock());
        assertEquals(1350000.0, items.get(1).getEffectivePrice());
        assertNull(items.get(1).getCustomerPrice());
        assertFalse(items.get(1).getInStock());
    }
}
