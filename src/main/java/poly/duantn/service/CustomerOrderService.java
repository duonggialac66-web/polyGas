package poly.duantn.service;

import poly.duantn.dto.CustomerOrderRequest;
import poly.duantn.dto.CustomerOrderResponse;
import poly.duantn.dto.CustomerOrderStatusRequest;
import poly.duantn.entity.enums.CustomerOrderStatus;

import java.util.List;
import java.util.UUID;

public interface CustomerOrderService {

    List<CustomerOrderResponse> getOrders(CustomerOrderStatus status, UUID customerId, UUID employeeId, String currentUsername, boolean isStaff);

    CustomerOrderResponse getOrderById(UUID id, String currentUsername, boolean isStaff);

    CustomerOrderResponse createOrder(CustomerOrderRequest request, String currentUsername, boolean isStaff);

    CustomerOrderResponse updateOrder(UUID id, CustomerOrderRequest request, String currentUsername, boolean isStaff);

    CustomerOrderResponse updateOrderStatus(UUID id, CustomerOrderStatusRequest request);

    void deleteOrder(UUID id, String currentUsername, boolean isStaff);
}
