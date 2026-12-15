package poly.duantn.service;

import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.DeliveryReportResponse;

import java.util.UUID;

/**
 * Đường hoàn thành đơn hàng DUY NHẤT của hệ thống.
 *
 * <p>Mọi luồng chốt đơn (shipper giao hàng, API /complete) phải đi qua service này.
 * Việc cập nhật trạng thái chung {@code PATCH /customer-orders/{id}/status} với
 * {@code COMPLETED} bị chặn để tránh hai đường trừ tồn song song.</p>
 */
public interface OrderCompletionService {

    /**
     * Hoàn thành đơn hàng đang giao: tạo phiếu giao gas, trừ tồn bình đầy,
     * cộng vỏ thu về và chuyển đơn sang COMPLETED.
     *
     * @param orderId         id đơn hàng
     * @param request         dữ liệu thanh toán + vỏ thu về
     * @param currentUsername username shipper đang đăng nhập
     * @return phiếu giao gas được tạo (report cuối cùng của đơn)
     */
    DeliveryReportResponse complete(UUID orderId, CompleteOrderRequest request, String currentUsername);
}
