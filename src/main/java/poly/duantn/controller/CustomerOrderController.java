package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CustomerOrderRequest;
import poly.duantn.dto.CustomerOrderResponse;
import poly.duantn.dto.CustomerOrderStatusRequest;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.service.CustomerOrderService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller quản lý Đơn Đặt Gas Trực Tuyến của Khách Hàng (/api/v1/customer-orders)
 */
@RestController
@RequestMapping("/api/v1/customer-orders")
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE', 'CUSTOMER') or hasAuthority('PERM_MANAGE_ORDERS')")
@RequiredArgsConstructor
@Slf4j
public class CustomerOrderController {

    private final CustomerOrderService customerOrderService;

    /**
     * Lấy danh sách đơn đặt gas (hỗ trợ lọc theo status, customerId, employeeId)
     * GET /api/v1/customer-orders
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerOrderResponse>>> getOrders(
            @RequestParam(required = false) CustomerOrderStatus status,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) UUID employeeId,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        List<CustomerOrderResponse> orders = customerOrderService.getOrders(status, customerId, employeeId, username, isStaff);
        return ResponseEntity.ok(ApiResponse.ok(orders, "Lấy danh sách đơn đặt gas thành công"));
    }

    /**
     * Lấy danh sách đơn đặt gas của chính khách hàng đang đăng nhập
     * GET /api/v1/customer-orders/my-orders
     */
    @GetMapping("/my-orders")
    public ResponseEntity<ApiResponse<List<CustomerOrderResponse>>> getMyOrders(
            @RequestParam(required = false) CustomerOrderStatus status,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        List<CustomerOrderResponse> orders = customerOrderService.getOrders(status, null, null, username, false);
        return ResponseEntity.ok(ApiResponse.ok(orders, "Lấy danh sách đơn hàng của bạn thành công"));
    }

    /**
     * Xem chi tiết đơn đặt gas kèm danh sách sản phẩm
     * GET /api/v1/customer-orders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> getOrderById(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        return ResponseEntity.ok(ApiResponse.ok(
                customerOrderService.getOrderById(id, username, isStaff),
                "Lấy chi tiết đơn đặt gas thành công"
        ));
    }

    /**
     * Tạo mới đơn đặt gas (tự động áp dụng giá riêng CustomerPrice nếu có)
     * POST /api/v1/customer-orders
     */
    @PostMapping
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> createOrder(
            @Valid @RequestBody CustomerOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        log.info("API POST /api/v1/customer-orders - user={}, isStaff={}", username, isStaff);
        CustomerOrderResponse created = customerOrderService.createOrder(request, username, isStaff);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo đơn đặt gas thành công"));
    }

    /**
     * Cập nhật thông tin đơn đặt gas (chỉ khi đơn đang PENDING hoặc CONFIRMED)
     * PUT /api/v1/customer-orders/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> updateOrder(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        CustomerOrderResponse updated = customerOrderService.updateOrder(id, request, username, isStaff);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật đơn đặt gas thành công"));
    }

    /**
     * Cập nhật trạng thái đơn đặt gas / Phân công shipper / Hủy đơn
     * PATCH /api/v1/customer-orders/{id}/status
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerOrderStatusRequest request,
            Authentication authentication
    ) {
        boolean isStaff = isStaff(authentication);
        String username = authentication != null ? authentication.getName() : null;

        if (!isStaff) {
            // Khách hàng chỉ được phép tự hủy đơn đang ở trạng thái PENDING của chính mình
            if (request.getStatus() != CustomerOrderStatus.CANCELLED) {
                throw new BadRequestException("Khách hàng chỉ có quyền hủy đơn hàng đang chờ xác nhận");
            }
            CustomerOrderResponse existing = customerOrderService.getOrderById(id, username, false);
            if (existing.getStatus() != CustomerOrderStatus.PENDING) {
                throw new BadRequestException("Không thể hủy đơn hàng đã được xác nhận hoặc đang giao");
            }
        }

        CustomerOrderResponse updated = customerOrderService.updateOrderStatus(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật trạng thái đơn hàng thành công"));
    }

    /**
     * Xóa đơn đặt gas (chỉ khi đơn đang PENDING hoặc CANCELLED)
     * DELETE /api/v1/customer-orders/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOrder(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        customerOrderService.deleteOrder(id, username, isStaff);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa đơn đặt gas thành công"));
    }

    private boolean isStaff(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())
                        || "ROLE_EMPLOYEE".equals(a.getAuthority())
                        || "PERM_MANAGE_ORDERS".equals(a.getAuthority()));
    }
}
