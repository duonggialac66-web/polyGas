package poly.duantn.phase0;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.CustomerOrderStatusRequest;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.DataScopeService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.OrderCompletionService;
import poly.duantn.service.impl.CustomerOrderServiceImpl;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 0 - P0-3: Chặn đường chốt đơn thứ hai qua PATCH /status.
 */
@ExtendWith(MockitoExtension.class)
class CustomerOrderStatusGuardTest {

    @Mock private CustomerOrderRepository customerOrderRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notificationService;
    @Mock private OrderCompletionService orderCompletionService;
    @Mock private DataScopeService dataScopeService;
    @Mock private AuthorizationService authorizationService;

    @InjectMocks private CustomerOrderServiceImpl service;

    @Test
    @DisplayName("TC-P0-3: updateStatus(COMPLETED) bị chặn, không lưu đơn")
    void updateStatus_completedIsBlocked() {
        UUID id = UUID.randomUUID();
        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .id(id)
                .orderCode("KH-TEST-002")
                .status(CustomerOrderStatus.DELIVERING)
                .build();
        when(customerOrderRepository.findById(id)).thenReturn(Optional.of(order));

        CustomerOrderStatusRequest request = new CustomerOrderStatusRequest();
        request.setStatus(CustomerOrderStatus.COMPLETED);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.updateOrderStatus(id, request));

        assertTrue(ex.getMessage().contains("Không thể chốt đơn"));
        verify(customerOrderRepository, never()).save(any());
        verify(orderCompletionService, never()).complete(any(), any(), any());
    }
}
