package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.PurchaseOrderRequest;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.service.PurchaseOrderService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST Controller quản lý Đơn đặt nhập hàng từ Nhà cung cấp (/api/v1/purchase-orders)
 */
@RestController
@RequestMapping("/api/v1/purchase-orders")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    /**
     * Lấy danh sách đơn đặt hàng NCC (lọc theo status, supplierId, khoảng ngày, từ khóa)
     * GET /api/v1/purchase-orders
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<PurchaseOrderResponse>>> getAllPurchaseOrders(
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/purchase-orders - status={}, supplierId={}", status, supplierId);
        List<PurchaseOrderResponse> list = purchaseOrderService.getAllPurchaseOrders(
                status, supplierId, fromDate, toDate, keyword);
        return ResponseEntity.ok(ApiResponse.ok(list, "Lấy danh sách đơn đặt hàng NCC thành công"));
    }

    /**
     * Xem chi tiết một đơn đặt hàng NCC kèm danh sách mặt hàng
     * GET /api/v1/purchase-orders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> getPurchaseOrderById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                purchaseOrderService.getPurchaseOrderById(id),
                "Lấy chi tiết đơn đặt hàng NCC thành công"
        ));
    }

    /**
     * Tạo đơn đặt hàng NCC mới (mặc định DRAFT)
     * POST /api/v1/purchase-orders
     */
    @PostMapping
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> createPurchaseOrder(
            @Valid @RequestBody PurchaseOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/purchase-orders - user={}", username);
        PurchaseOrderResponse created = purchaseOrderService.createPurchaseOrder(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo đơn đặt hàng NCC thành công"));
    }

    /**
     * Cập nhật đơn đặt hàng NCC (chỉ áp dụng khi chưa ở trạng thái kết thúc)
     * PUT /api/v1/purchase-orders/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> updatePurchaseOrder(
            @PathVariable UUID id,
            @Valid @RequestBody PurchaseOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API PUT /api/v1/purchase-orders/{} - user={}", id, username);
        PurchaseOrderResponse updated = purchaseOrderService.updatePurchaseOrder(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật đơn đặt hàng NCC thành công"));
    }

    /**
     * Cập nhật trạng thái đơn đặt hàng NCC (DRAFT -> CONFIRMED -> RECEIVED / CANCELLED)
     * PATCH /api/v1/purchase-orders/{id}/status
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> updateStatus(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body
    ) {
        String statusStr = body != null ? body.get("status") : null;
        if (statusStr == null || statusStr.trim().isEmpty()) {
            throw new BadRequestException("Vui lòng truyền trạng thái mới (DRAFT, CONFIRMED, RECEIVED, CANCELLED)");
        }
        PurchaseOrderStatus status;
        try {
            status = PurchaseOrderStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Trạng thái đơn đặt hàng không hợp lệ: " + statusStr);
        }
        PurchaseOrderResponse updated = purchaseOrderService.updateStatus(id, status);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật trạng thái đơn đặt hàng NCC thành công"));
    }

    /**
     * Xóa đơn đặt hàng NCC (chỉ áp dụng khi DRAFT hoặc CANCELLED)
     * DELETE /api/v1/purchase-orders/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePurchaseOrder(@PathVariable UUID id) {
        log.info("API DELETE /api/v1/purchase-orders/{}", id);
        purchaseOrderService.deletePurchaseOrder(id);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa đơn đặt hàng NCC thành công"));
    }
}
