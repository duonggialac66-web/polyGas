package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.AdjustShiftRequest;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.DeliveryShiftRequest;
import poly.duantn.dto.DeliveryShiftResponse;
import poly.duantn.entity.enums.DeliveryShiftStatus;
import poly.duantn.service.DeliveryShiftService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * API quản trị ca giao hàng (chuyến giao) của shipper — chỉ ADMIN.
 * Base: /api/v1/admin/delivery-shifts
 */
@RestController
@RequestMapping("/api/v1/admin/delivery-shifts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class DeliveryShiftController {

    private final DeliveryShiftService deliveryShiftService;

    /**
     * Danh sách ca giao hàng, lọc theo trạng thái / shipper / khoảng ngày giao
     * GET /api/v1/admin/delivery-shifts
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<DeliveryShiftResponse>>> getShifts(
            @RequestParam(required = false) DeliveryShiftStatus status,
            @RequestParam(required = false) UUID shipperId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        List<DeliveryShiftResponse> shifts = deliveryShiftService.getShifts(status, shipperId, fromDate, toDate);
        return ResponseEntity.ok(ApiResponse.ok(shifts, "Lấy danh sách ca giao hàng thành công"));
    }

    /**
     * Xem chi tiết một ca giao hàng (phiếu bàn giao + đơn hàng + báo cáo)
     * GET /api/v1/admin/delivery-shifts/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DeliveryShiftResponse>> getShiftById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                deliveryShiftService.getShiftById(id),
                "Lấy chi tiết ca giao hàng thành công"
        ));
    }

    /**
     * Admin lập phiếu bàn giao hàng hóa cho shipper và phân công đơn hàng
     * POST /api/v1/admin/delivery-shifts
     */
    @PostMapping
    public ResponseEntity<ApiResponse<DeliveryShiftResponse>> createShift(
            @Valid @RequestBody DeliveryShiftRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        DeliveryShiftResponse created = deliveryShiftService.createShift(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Lập phiếu bàn giao và phân công shipper thành công"));
    }

    /**
     * Admin kiểm tra và xác nhận báo cáo cuối ca của shipper
     * POST /api/v1/admin/delivery-shifts/{id}/approve
     */
    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<DeliveryShiftResponse>> approveShift(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        DeliveryShiftResponse approved = deliveryShiftService.approveShift(id, username);
        return ResponseEntity.ok(ApiResponse.ok(approved, "Đã duyệt báo cáo ca giao hàng"));
    }

    /**
     * Admin yêu cầu shipper điều chỉnh lại báo cáo cuối ca
     * POST /api/v1/admin/delivery-shifts/{id}/request-adjustment
     */
    @PostMapping("/{id}/request-adjustment")
    public ResponseEntity<ApiResponse<DeliveryShiftResponse>> requestAdjustment(
            @PathVariable UUID id,
            @Valid @RequestBody AdjustShiftRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        DeliveryShiftResponse updated = deliveryShiftService.requestAdjustment(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã gửi yêu cầu điều chỉnh báo cáo cho shipper"));
    }
}
