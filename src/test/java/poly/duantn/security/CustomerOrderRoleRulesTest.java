package poly.duantn.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import poly.duantn.controller.CustomerOrderController;
import poly.duantn.dto.CustomerOrderResponse;
import poly.duantn.dto.CustomerOrderStatusRequest;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.CustomerOrderService;
import poly.duantn.service.DataScopeService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.OrderCompletionService;
import poly.duantn.service.impl.CustomerOrderServiceImpl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerOrderRoleRulesTest {

    @Mock private CustomerOrderService mockOrderService;

    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private NotificationService notificationService;
    @Mock private OrderCompletionService orderCompletionService;
    @Mock private DataScopeService dataScopeService;
    @Mock private AuthorizationService authorizationService;

    @InjectMocks private CustomerOrderServiceImpl customerOrderServiceImpl;

    private Authentication auth(String username, String... authorities) {
        List<SimpleGrantedAuthority> list = java.util.Arrays.stream(authorities)
                .map(SimpleGrantedAuthority::new)
                .toList();
        return new UsernamePasswordAuthenticationToken(username, null, list);
    }

    @Test
    @DisplayName("Admin/Nhân viên không được phép xóa đơn đặt gas của khách ở bất kỳ trạng thái nào (Controller)")
    void adminCannotDeleteCustomerOrderInController() {
        CustomerOrderController controller = new CustomerOrderController(mockOrderService);
        Authentication adminAuth = auth("admin", "ROLE_ADMIN", "ROLE_OWNER",
                PermissionCode.SALES_ORDER_CANCEL.authority());

        assertThrows(AccessDeniedException.class,
                () -> controller.deleteOrder(UUID.randomUUID(), adminAuth));
        verifyNoInteractions(mockOrderService);
    }

    @Test
    @DisplayName("Admin/Nhân viên bị chặn xóa đơn ở Service bất kể trạng thái đơn hàng")
    void staffCannotDeleteCustomerOrderInService() {
        UUID orderId = UUID.randomUUID();
        assertThrows(AccessDeniedException.class,
                () -> customerOrderServiceImpl.deleteOrder(orderId, "admin", true));
        verifyNoInteractions(customerOrderRepository);
    }

    @Test
    @DisplayName("Admin bị chặn chuyển trạng thái sang DELIVERING qua PATCH /status")
    void adminCannotStartDeliveringViaStatusEndpoint() {
        CustomerOrderController controller = new CustomerOrderController(mockOrderService);
        Authentication adminAuth = auth("admin", "ROLE_ADMIN",
                PermissionCode.SALES_ORDER_UPDATE.authority(),
                PermissionCode.DELIVERY_ASSIGN.authority());

        CustomerOrderStatusRequest req = CustomerOrderStatusRequest.builder()
                .status(CustomerOrderStatus.DELIVERING)
                .build();

        assertThrows(AccessDeniedException.class,
                () -> controller.updateStatus(UUID.randomUUID(), req, adminAuth));
        verifyNoInteractions(mockOrderService);
    }

    @Test
    @DisplayName("Shipper không có quyền điều phối không thể gọi PATCH /status để hủy hay gán đơn")
    void shipperCannotUseAdminStatusEndpoint() {
        CustomerOrderController controller = new CustomerOrderController(mockOrderService);
        Authentication shipperAuth = auth("shipper01", "ROLE_EMPLOYEE",
                PermissionCode.DRIVER_OWN_DELIVERIES_VIEW.authority());

        CustomerOrderStatusRequest req = CustomerOrderStatusRequest.builder()
                .status(CustomerOrderStatus.CANCELLED)
                .cancelReason("Tự hủy")
                .build();

        assertThrows(AccessDeniedException.class,
                () -> controller.updateStatus(UUID.randomUUID(), req, shipperAuth));
        verifyNoInteractions(mockOrderService);
    }

    @Test
    @DisplayName("Admin có quyền phân công shipper (ASSIGNED)")
    void adminCanAssignShipper() {
        CustomerOrderController controller = new CustomerOrderController(mockOrderService);
        UUID orderId = UUID.randomUUID();
        UUID shipperId = UUID.randomUUID();
        Authentication adminAuth = auth("admin", "ROLE_ADMIN",
                PermissionCode.DELIVERY_ASSIGN.authority());

        CustomerOrderStatusRequest req = CustomerOrderStatusRequest.builder()
                .status(CustomerOrderStatus.ASSIGNED)
                .assignedEmployeeId(shipperId)
                .build();

        CustomerOrderResponse expected = CustomerOrderResponse.builder()
                .id(orderId)
                .status(CustomerOrderStatus.ASSIGNED)
                .build();
        when(mockOrderService.updateOrderStatus(orderId, req)).thenReturn(expected);

        var response = controller.updateStatus(orderId, req, adminAuth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(CustomerOrderStatus.ASSIGNED, response.getBody().getData().getStatus());
    }

    @Test
    @DisplayName("Service chặn chuyển DELIVERING qua updateOrderStatus và chặn hủy đơn khi đang DELIVERING")
    void serviceBlocksDeliveringTransitionAndCancellingDeliveringOrder() {
        UUID orderId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        when(dataScopeService.currentUserId()).thenReturn(adminId);
        when(authorizationService.has(adminId, PermissionCode.SALES_ORDER_VIEW)).thenReturn(false);

        CustomerOrderEntity assignedOrder = CustomerOrderEntity.builder()
                .id(orderId).orderCode("ORD-100").status(CustomerOrderStatus.ASSIGNED).build();
        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(assignedOrder));

        assertThrows(BadRequestException.class, () -> customerOrderServiceImpl.updateOrderStatus(
                orderId, CustomerOrderStatusRequest.builder().status(CustomerOrderStatus.DELIVERING).build()));

        CustomerOrderEntity deliveringOrder = CustomerOrderEntity.builder()
                .id(orderId).orderCode("ORD-100").status(CustomerOrderStatus.DELIVERING).build();
        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(deliveringOrder));

        assertThrows(BadRequestException.class, () -> customerOrderServiceImpl.updateOrderStatus(
                orderId, CustomerOrderStatusRequest.builder()
                        .status(CustomerOrderStatus.CANCELLED)
                        .cancelReason("Admin cố hủy khi đang giao")
                        .build()));
    }

    @Test
    @DisplayName("Chỉ đúng shipper được phân công mới bắt đầu giao được qua acceptOrder")
    void onlyAssignedShipperCanAcceptOrder() {
        UUID orderId = UUID.randomUUID();
        UUID shipperId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();

        User shipper = User.builder().id(shipperId).username("shipper01").name("Nguyễn Văn Giao").build();
        User admin = User.builder().id(adminId).username("admin").name("Admin").build();

        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .id(orderId)
                .orderCode("ORD-200")
                .status(CustomerOrderStatus.ASSIGNED)
                .assignedEmployee(shipper)
                .build();

        when(customerOrderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(userRepository.findByUsername("shipper01")).thenReturn(Optional.of(shipper));
        when(customerOrderRepository.save(any(CustomerOrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(BadRequestException.class,
                () -> customerOrderServiceImpl.acceptOrder(orderId, "admin"));

        CustomerOrderResponse accepted = customerOrderServiceImpl.acceptOrder(orderId, "shipper01");
        assertEquals(CustomerOrderStatus.DELIVERING, accepted.getStatus());
    }
}
