package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.PurchaseOrderRequest;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.dto.PurchaseOrderSupplierResponseRequest;
import poly.duantn.dto.SupplierPriceHistoryResponse;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.security.RequirePermission;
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
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    /**
     * Lấy danh sách đơn đặt hàng NCC (lọc theo status, supplierId, khoảng ngày, từ khóa)
     * GET /api/v1/purchase-orders
     */
    @GetMapping
    @RequirePermission(PermissionCode.PURCHASE_ORDER_VIEW)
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
    @RequirePermission(PermissionCode.PURCHASE_ORDER_VIEW)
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
    @RequirePermission(PermissionCode.PURCHASE_ORDER_CREATE)
    @Audit(action = "PO_CREATE", entity = "PurchaseOrder")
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
    @RequirePermission(PermissionCode.PURCHASE_ORDER_UPDATE)
    @Audit(action = "PO_UPDATE", entity = "PurchaseOrder")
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
    @RequirePermission(PermissionCode.PURCHASE_ORDER_UPDATE)
    @Audit(action = "PO_STATUS_UPDATE", entity = "PurchaseOrder")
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
     * Trình duyệt nội bộ đơn đặt hàng NCC (DRAFT -> SUBMITTED)
     * POST /api/v1/purchase-orders/{id}/submit
     */
    @PostMapping("/{id}/submit")
    @RequirePermission(PermissionCode.PURCHASE_ORDER_SUBMIT)
    @Audit(action = "PO_SUBMIT", entity = "PurchaseOrder")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> submit(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/purchase-orders/{}/submit - user={}", id, username);
        PurchaseOrderResponse updated = purchaseOrderService.submit(id, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Trình duyệt nội bộ đơn đặt hàng NCC thành công"));
    }

    /**
     * Duyệt nội bộ đơn đặt hàng NCC (SUBMITTED -> AWAITING_SUPPLIER: Chờ NCC xác nhận)
     * POST /api/v1/purchase-orders/{id}/approve
     */
    @PostMapping("/{id}/approve")
    @RequirePermission(PermissionCode.PURCHASE_ORDER_APPROVE)
    @Audit(action = "PO_APPROVE", entity = "PurchaseOrder")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> approve(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/purchase-orders/{}/approve - user={}", id, username);
        PurchaseOrderResponse updated = purchaseOrderService.approve(id, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Duyệt nội bộ thành công, đang chờ NCC xác nhận"));
    }

    /**
     * Ghi nhận phản hồi từ Nhà cung cấp: Xác nhận (kèm chia đợt) / Từ chối / Báo giá lại
     * POST /api/v1/purchase-orders/{id}/supplier-response
     */
    @PostMapping("/{id}/supplier-response")
    @RequirePermission(PermissionCode.PURCHASE_ORDER_UPDATE)
    @Audit(action = "PO_SUPPLIER_RESPONSE", entity = "PurchaseOrder")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> recordSupplierResponse(
            @PathVariable UUID id,
            @Valid @RequestBody PurchaseOrderSupplierResponseRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/purchase-orders/{}/supplier-response - type={}, user={}",
                id, request != null ? request.getResponseType() : null, username);
        PurchaseOrderResponse updated = purchaseOrderService.recordSupplierResponse(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã ghi nhận phản hồi từ nhà cung cấp"));
    }

    /**
     * Xem lịch sử giá gần nhất của nhà cung cấp
     * GET /api/v1/purchase-orders/supplier-price-history?supplierId=...&inventoryId=...
     */
    @GetMapping("/supplier-price-history")
    @RequirePermission(PermissionCode.PURCHASE_ORDER_VIEW)
    public ResponseEntity<ApiResponse<List<SupplierPriceHistoryResponse>>> getSupplierPriceHistory(
            @RequestParam UUID supplierId,
            @RequestParam(required = false) UUID inventoryId
    ) {
        List<SupplierPriceHistoryResponse> list = purchaseOrderService.getSupplierPriceHistory(supplierId, inventoryId);
        return ResponseEntity.ok(ApiResponse.ok(list, "Lấy lịch sử giá nhà cung cấp thành công"));
    }

    /**
     * Phase 2 - P2-5: Hủy đơn đặt hàng NCC kèm lý do
     * POST /api/v1/purchase-orders/{id}/cancel
     */
    @PostMapping("/{id}/cancel")
    @RequirePermission(PermissionCode.PURCHASE_ORDER_CANCEL)
    @Audit(action = "PO_CANCEL", entity = "PurchaseOrder")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> cancel(
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, String> body,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        String reason = body != null ? body.getOrDefault("reason", "") : "";
        log.info("API POST /api/v1/purchase-orders/{}/cancel - user={}", id, username);
        PurchaseOrderResponse updated = purchaseOrderService.cancelWithReason(id, reason, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Hủy đơn đặt hàng NCC thành công"));
    }

    /**
     * Xóa đơn đặt hàng NCC (chỉ áp dụng khi DRAFT hoặc CANCELLED)
     * DELETE /api/v1/purchase-orders/{id}
     */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCode.PURCHASE_ORDER_UPDATE)
    @Audit(action = "PO_DELETE", entity = "PurchaseOrder")
    public ResponseEntity<ApiResponse<Void>> deletePurchaseOrder(@PathVariable UUID id) {
        log.info("API DELETE /api/v1/purchase-orders/{}", id);
        purchaseOrderService.deletePurchaseOrder(id);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa đơn đặt hàng NCC thành công"));
    }
}
