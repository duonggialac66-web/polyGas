package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.DeliveryShiftResponse;
import poly.duantn.dto.ShiftReportRequest;
import poly.duantn.service.DeliveryShiftService;

import java.util.List;
import java.util.UUID;

/**
 * API ca giao hàng dành cho shipper (tài khoản EMPLOYEE) — chỉ thao tác trên ca của chính mình.
 * Base: /api/v1/shipper/delivery-shifts
 */
@RestController
@RequestMapping("/api/v1/shipper/delivery-shifts")
@PreAuthorize("hasRole('EMPLOYEE')")
@RequiredArgsConstructor
public class ShipperShiftController {

    private final DeliveryShiftService deliveryShiftService;

    /**
     * Danh sách ca giao hàng được phân công cho shipper hiện tại
     * GET /api/v1/shipper/delivery-shifts
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<DeliveryShiftResponse>>> getMyShifts(Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        List<DeliveryShiftResponse> shifts = deliveryShiftService.getMyShifts(username);
        return ResponseEntity.ok(ApiResponse.ok(shifts, "Lấy danh sách ca giao hàng của bạn thành công"));
    }

    /**
     * Xem chi tiết một ca giao hàng của shipper hiện tại
     * GET /api/v1/shipper/delivery-shifts/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DeliveryShiftResponse>> getMyShiftById(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(ApiResponse.ok(
                deliveryShiftService.getMyShiftById(id, username),
                "Lấy chi tiết ca giao hàng thành công"
        ));
    }

    /**
     * Shipper xác nhận nhận ca giao hàng (WAITING_CONFIRM → IN_PROGRESS)
     * POST /api/v1/shipper/delivery-shifts/{id}/confirm
     */
    @PostMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<DeliveryShiftResponse>> confirmShift(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        DeliveryShiftResponse updated = deliveryShiftService.confirmShift(id, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã xác nhận nhận ca giao hàng"));
    }

    /**
     * Shipper kết thúc ca và gửi báo cáo cho admin
     * POST /api/v1/shipper/delivery-shifts/{id}/submit-report
     */
    @PostMapping("/{id}/submit-report")
    public ResponseEntity<ApiResponse<DeliveryShiftResponse>> submitReport(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ShiftReportRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        DeliveryShiftResponse updated = deliveryShiftService.submitReport(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã gửi báo cáo ca giao hàng cho admin"));
    }

    /**
     * Shipper điều chỉnh lại báo cáo giao của một đơn trong ca khi admin yêu cầu điều chỉnh
     * PUT /api/v1/shipper/delivery-shifts/{shiftId}/orders/{orderId}/adjust
     */
    @PutMapping("/{shiftId}/orders/{orderId}/adjust")
    public ResponseEntity<ApiResponse<DeliveryReportResponse>> adjustOrderDelivery(
            @PathVariable UUID shiftId,
            @PathVariable UUID orderId,
            @Valid @RequestBody CompleteOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        DeliveryReportResponse report = deliveryShiftService.adjustOrderDelivery(shiftId, orderId, request, username);
        return ResponseEntity.ok(ApiResponse.ok(report, "Đã điều chỉnh báo cáo giao hàng"));
    }
}
