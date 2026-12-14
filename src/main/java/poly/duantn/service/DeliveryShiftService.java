package poly.duantn.service;

import poly.duantn.dto.AdjustShiftRequest;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.DeliveryShiftRequest;
import poly.duantn.dto.DeliveryShiftResponse;
import poly.duantn.dto.ShiftReportRequest;
import poly.duantn.dto.ShipperSummaryResponse;
import poly.duantn.entity.enums.DeliveryShiftStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ quản lý ca giao hàng (chuyến giao) của shipper:
 * lập phiếu bàn giao, xác nhận nhận ca, gửi báo cáo cuối ca, duyệt / yêu cầu điều chỉnh báo cáo.
 */
public interface DeliveryShiftService {

    // ===== ADMIN =====

    List<DeliveryShiftResponse> getShifts(DeliveryShiftStatus status, UUID shipperId,
                                          LocalDate fromDate, LocalDate toDate);

    DeliveryShiftResponse getShiftById(UUID id);

    DeliveryShiftResponse createShift(DeliveryShiftRequest request, String adminUsername);

    DeliveryShiftResponse approveShift(UUID id, String adminUsername);

    DeliveryShiftResponse requestAdjustment(UUID id, AdjustShiftRequest request, String adminUsername);

    List<ShipperSummaryResponse> getShipperSummaries();

    // ===== SHIPPER =====

    List<DeliveryShiftResponse> getMyShifts(String shipperUsername);

    DeliveryShiftResponse getMyShiftById(UUID id, String shipperUsername);

    DeliveryShiftResponse confirmShift(UUID id, String shipperUsername);

    DeliveryShiftResponse submitReport(UUID id, ShiftReportRequest request, String shipperUsername);

    /**
     * Shipper điều chỉnh lại kết quả giao (báo cáo giao gas) của một đơn trong ca khi admin yêu cầu điều chỉnh.
     */
    DeliveryReportResponse adjustOrderDelivery(UUID shiftId, UUID orderId, CompleteOrderRequest request,
                                               String shipperUsername);
}
