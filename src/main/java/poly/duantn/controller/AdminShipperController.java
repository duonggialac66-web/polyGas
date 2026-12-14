package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.ShipperSummaryResponse;
import poly.duantn.service.DeliveryShiftService;

import java.util.List;

/**
 * API quản lý danh sách shipper kèm thống kê giao hàng — chỉ ADMIN.
 * Base: /api/v1/admin/shippers
 */
@RestController
@RequestMapping("/api/v1/admin/shippers")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminShipperController {

    private final DeliveryShiftService deliveryShiftService;

    /**
     * Danh sách shipper (tài khoản EMPLOYEE) kèm ca đang mở và thống kê giao hàng
     * GET /api/v1/admin/shippers
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ShipperSummaryResponse>>> getShipperSummaries() {
        return ResponseEntity.ok(ApiResponse.ok(
                deliveryShiftService.getShipperSummaries(),
                "Lấy danh sách shipper thành công"
        ));
    }
}
