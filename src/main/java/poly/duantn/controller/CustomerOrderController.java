package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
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
        if (isEmployeeOnly(authentication)) {
            // Nhân viên giao hàng chỉ được xem danh sách đơn được phân công cho chính mình
            List<CustomerOrderResponse> orders = customerOrderService.getShipperOrders(status, username);
            return ResponseEntity.ok(ApiResponse.ok(orders, "Lấy danh sách đơn đặt gas thành công"));
        }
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
        if (isEmployeeOnly(authentication)) {
            return ResponseEntity.ok(ApiResponse.ok(
                    customerOrderService.getShipperOrderById(id, username),
                    "Lấy chi tiết đơn đặt gas thành công"
            ));
        }
        boolean isStaff = isStaff(authentication);
        return ResponseEntity.ok(ApiResponse.ok(
                customerOrderService.getOrderById(id, username, isStaff),
                "Lấy chi tiết đơn đặt gas thành công"
        ));
    }

    /**
     * Tạo mới đơn đặt gas.
     * Khách hàng → QUOTE_REQUESTED (chờ admin báo giá).
     * Nhân viên → PENDING hoặc ASSIGNED (có sẵn giá).
     * POST /api/v1/customer-orders
     */
    @PostMapping
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> createOrder(
            @Valid @RequestBody CustomerOrderRequest request,
            Authentication authentication
    ) {
        denyEmployeeOnly(authentication, "tạo đơn hàng");
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        log.info("API POST /api/v1/customer-orders - user={}, isStaff={}", username, isStaff);
        CustomerOrderResponse created = customerOrderService.createOrder(request, username, isStaff);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo đơn đặt gas thành công"));
    }

    /**
     * Cập nhật thông tin đơn đặt gas (chỉ khi đơn đang QUOTE_REQUESTED hoặc PENDING)
     * PUT /api/v1/customer-orders/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> updateOrder(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerOrderRequest request,
            Authentication authentication
    ) {
        denyEmployeeOnly(authentication, "chỉnh sửa đơn hàng");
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
        denyEmployeeOnly(authentication, "cập nhật trạng thái đơn hàng");
        boolean isStaff = isStaff(authentication);
        String username = authentication != null ? authentication.getName() : null;

        if (!isStaff) {
            // Khách hàng chỉ được phép tự hủy đơn đang ở trạng thái QUOTE_REQUESTED hoặc PENDING
            if (request.getStatus() != CustomerOrderStatus.CANCELLED) {
                throw new BadRequestException("Khách hàng chỉ có quyền hủy đơn hàng đang chờ xác nhận");
            }
            if (request.getAssignedEmployeeId() != null) {
                throw new BadRequestException("Khách hàng không có quyền phân công nhân viên giao hàng");
            }
            request.setAssignedEmployeeId(null);
            CustomerOrderResponse existing = customerOrderService.getOrderById(id, username, false);
            if (existing.getStatus() != CustomerOrderStatus.QUOTE_REQUESTED
                    && existing.getStatus() != CustomerOrderStatus.PENDING) {
                throw new BadRequestException("Không thể hủy đơn hàng đã được xác nhận hoặc đang giao");
            }
        }

        CustomerOrderResponse updated = customerOrderService.updateOrderStatus(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật trạng thái đơn hàng thành công"));
    }

    /**
     * Admin báo giá cho đơn hàng đang ở trạng thái QUOTE_REQUESTED.
     * POST /api/v1/customer-orders/{id}/quote
     */
    @PostMapping("/{id}/quote")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> submitQuote(
            @PathVariable UUID id,
            @Valid @RequestBody QuoteRequest request,
            Authentication authentication
    ) {
        CustomerOrderResponse updated = customerOrderService.submitQuote(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã báo giá cho đơn hàng thành công"));
    }

    /**
     * Khách hàng xác nhận báo giá (chuyển sang PENDING).
     * POST /api/v1/customer-orders/{id}/confirm
     */
    @PostMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> confirmQuote(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        CustomerOrderResponse updated = customerOrderService.confirmOrRejectQuote(id, username, true);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã xác nhận báo giá thành công"));
    }

    /**
     * Khách hàng từ chối báo giá (chuyển sang REJECTED).
     * POST /api/v1/customer-orders/{id}/reject
     */
    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> rejectQuote(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        CustomerOrderResponse updated = customerOrderService.confirmOrRejectQuote(id, username, false);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã từ chối báo giá"));
    }

    /**
     * Xóa đơn đặt gas (chỉ khi đơn đang QUOTE_REQUESTED, PENDING, CANCELLED hoặc REJECTED)
     * DELETE /api/v1/customer-orders/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOrder(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        denyEmployeeOnly(authentication, "xóa đơn hàng");
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        customerOrderService.deleteOrder(id, username, isStaff);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa đơn đặt gas thành công"));
    }

    /**
     * Shipper nhận đơn hàng được phân công (ASSIGNED → DELIVERING)
     * PUT /api/v1/customer-orders/{id}/accept
     */
    @PutMapping("/{id}/accept")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> acceptOrder(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        CustomerOrderResponse updated = customerOrderService.acceptOrder(id, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã nhận đơn hàng thành công"));
    }

    /**
     * Shipper hoàn thành đơn hàng (DELIVERING → COMPLETED).
     * Tự động tạo phiếu báo cáo giao gas, cập nhật tồn kho và xử lý thanh toán.
     * PUT /api/v1/customer-orders/{id}/complete
     */
    @PutMapping("/{id}/complete")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<DeliveryReportResponse>> completeOrder(
            @PathVariable UUID id,
            @Valid @RequestBody CompleteOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        DeliveryReportResponse report = customerOrderService.completeOrder(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(report, "Đã hoàn thành đơn hàng và tạo phiếu giao gas"));
    }

    /**
     * Shipper đánh dấu giao thất bại (DELIVERING → FAILED), bắt buộc nhập lý do.
     * PUT /api/v1/customer-orders/{id}/fail
     */
    @PutMapping("/{id}/fail")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> failOrder(
            @PathVariable UUID id,
            @Valid @RequestBody FailOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        CustomerOrderResponse updated = customerOrderService.failOrder(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã đánh dấu giao hàng thất bại"));
    }

    /**
     * Lấy danh sách đơn hàng được phân công cho shipper hiện tại
     * GET /api/v1/customer-orders/shipper/orders
     */
    @GetMapping("/shipper/orders")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<CustomerOrderResponse>>> getShipperOrders(
            @RequestParam(required = false) CustomerOrderStatus status,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        // Shipper là nhân viên → isStaff = true, nhưng không truyền employeeId để service tự lọc theo username
        List<CustomerOrderResponse> orders = customerOrderService.getShipperOrders(status, username);
        return ResponseEntity.ok(ApiResponse.ok(orders, "Lấy danh sách đơn hàng của shipper thành công"));
    }

    private boolean isStaff(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_EMPLOYEE".equals(a.getAuthority()));
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    /**
     * Nhân viên (không phải ADMIN) chỉ được thao tác trên đơn hàng thông qua các API giao hàng được phân công.
     */
    private boolean isEmployeeOnly(Authentication authentication) {
        if (authentication == null || isAdmin(authentication)) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_EMPLOYEE".equals(a.getAuthority()));
    }

    private void denyEmployeeOnly(Authentication authentication, String action) {
        if (isEmployeeOnly(authentication)) {
            throw new AccessDeniedException("Nhân viên giao hàng không có quyền " + action);
        }
    }
}
