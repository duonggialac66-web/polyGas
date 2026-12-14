package poly.duantn.service;

import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.CustomerOrderRequest;
import poly.duantn.dto.CustomerOrderResponse;
import poly.duantn.dto.CustomerOrderStatusRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.FailOrderRequest;
import poly.duantn.dto.QuoteRequest;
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
     * Admin báo giá cho đơn hàng đang ở trạng thái QUOTE_REQUESTED.
     * Chuyển trạng thái sang QUOTED và gửi thông báo cho khách hàng.
     */
    CustomerOrderResponse submitQuote(UUID orderId, QuoteRequest request);

    /**
     * Khách hàng xác nhận báo giá (accepted=true → PENDING, accepted=false → REJECTED).
     */
    CustomerOrderResponse confirmOrRejectQuote(UUID orderId, String currentUsername, boolean accepted);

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
     * Shipper đánh dấu giao hàng thất bại (DELIVERING → FAILED).
     * Bắt buộc nhập lý do; tồn kho được giữ nguyên và hoàn lại khi admin duyệt báo cáo ca.
     */
    CustomerOrderResponse failOrder(UUID orderId, FailOrderRequest request, String currentUsername);

    /**
     * Lấy danh sách đơn hàng được phân công cho shipper hiện tại.
     * Chỉ hiển thị đơn có assignedEmployee = shipper đăng nhập.
     */
    List<CustomerOrderResponse> getShipperOrders(CustomerOrderStatus status, String currentUsername);

    /**
     * Shipper xem chi tiết một đơn hàng — chỉ được xem đơn được phân công cho chính mình.
     */
    CustomerOrderResponse getShipperOrderById(UUID id, String currentUsername);
}
