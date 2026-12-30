package poly.duantn.service;

import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.CustomerOrderHistoryResponse;
import poly.duantn.dto.CustomerOrderRequest;
import poly.duantn.dto.CustomerOrderResponse;
import poly.duantn.dto.CustomerOrderStatusRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.QuoteRequest;
import poly.duantn.dto.UserResponse;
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

    /**
     * Admin cập nhật giá cho đơn hàng (đang chờ cập nhật giá hoặc chờ phân công).
     * Đơn giá tối thiểu 1.000 ₫. Sau khi cập nhật, đơn tự động chuyển sang PENDING
     * (khách đã xác nhận qua điện thoại, không cần xác nhận lại trên hệ thống).
     */
    CustomerOrderResponse submitQuote(UUID orderId, QuoteRequest request);

    /**
     * Shipper nhận đơn hàng (ASSIGNED → DELIVERING).
     * Kiểm tra shipper đúng người được phân công.
     */
    CustomerOrderResponse acceptOrder(UUID orderId, String currentUsername);

    /**
     * Shipper hoàn thành đơn hàng (DELIVERING → COMPLETED).
     * Tự động tạo phiếu báo cáo giao gas, cập nhật tồn kho và xử lý thanh toán.
     */
    DeliveryReportResponse completeOrder(UUID orderId, CompleteOrderRequest request, String currentUsername);

    /**
     * Lấy danh sách đơn hàng được phân công cho shipper hiện tại.
     * Chỉ hiển thị đơn có assignedEmployee = shipper đăng nhập.
     */
    List<CustomerOrderResponse> getShipperOrders(CustomerOrderStatus status, String currentUsername);

    /**
     * Danh sách nhân viên có thể được phân công giao hàng: tài khoản đang hoạt động
     * (không phải CUSTOMER) và vai trò có quyền {@code DRIVER_OWN_DELIVERIES_VIEW}.
     */
    List<UserResponse> getAssignableShippers();

    /**
     * Lấy lịch sử sửa đổi, xác nhận & quy trách nhiệm của đơn đặt hàng.
     */
    List<CustomerOrderHistoryResponse> getOrderHistory(UUID orderId, String currentUsername, boolean isStaff);

    /**
     * Shipper từ chối / hoàn trả đơn được phân công (ASSIGNED -> PENDING) kèm lý do.
     */
    CustomerOrderResponse rejectAssignment(UUID orderId, String reason, String currentUsername);
}
