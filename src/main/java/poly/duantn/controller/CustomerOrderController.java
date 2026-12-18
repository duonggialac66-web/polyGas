package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.BadRequestException;
import poly.duantn.security.RequirePermission;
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
        boolean isStaff = isStaff(authentication);
        if (isStaff && !hasAnyPermission(authentication,
                PermissionCode.SALES_ORDER_VIEW, PermissionCode.DRIVER_OWN_DELIVERIES_VIEW,
                PermissionCode.COD_VIEW)) {
            throw new AccessDeniedException("Bạn không có quyền xem danh sách đơn đặt gas");
        }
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
     * Danh sách nhân viên có thể phân công giao hàng (đang giữ vai trò SHIPPER).
     * GET /api/v1/customer-orders/assignable-shippers
     */
    @GetMapping("/assignable-shippers")
    @RequirePermission(
            value = {PermissionCode.SALES_ORDER_VIEW, PermissionCode.COD_VIEW},
            logical = RequirePermission.Logical.OR)
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAssignableShippers() {
        return ResponseEntity.ok(ApiResponse.ok(
                customerOrderService.getAssignableShippers(),
                "Lấy danh sách nhân viên giao hàng thành công"
        ));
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
        if (isStaff && !hasAnyPermission(authentication,
                PermissionCode.SALES_ORDER_VIEW, PermissionCode.DRIVER_OWN_DELIVERIES_VIEW)) {
            throw new AccessDeniedException("Bạn không có quyền xem chi tiết đơn đặt gas");
        }
        return ResponseEntity.ok(ApiResponse.ok(
                customerOrderService.getOrderById(id, username, isStaff),
                "Lấy chi tiết đơn đặt gas thành công"
        ));
    }

    /**
     * Tạo mới đơn đặt gas.
     * Khách hàng → QUOTE_REQUESTED (chờ admin gọi xác nhận & cập nhật giá).
     * Nhân viên → PENDING hoặc ASSIGNED (có sẵn giá).
     * POST /api/v1/customer-orders
     */
    @PostMapping
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> createOrder(
            @Valid @RequestBody CustomerOrderRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        if (isStaff && !hasAnyPermission(authentication, PermissionCode.SALES_ORDER_CREATE)) {
            throw new AccessDeniedException("Bạn không có quyền tạo đơn đặt gas");
        }
        if (isStaff && request.getAssignedEmployeeId() != null
                && !hasAnyPermission(authentication,
                        PermissionCode.DELIVERY_ASSIGN, PermissionCode.SALES_ORDER_UPDATE)) {
            throw new AccessDeniedException("Bạn không có quyền phân công shipper khi tạo đơn");
        }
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
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        if (isStaff && !hasAnyPermission(authentication,
                PermissionCode.SALES_ORDER_UPDATE, PermissionCode.SALES_ORDER_CONFIRM)) {
            throw new AccessDeniedException("Bạn không có quyền cập nhật đơn đặt gas");
        }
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

        if (isStaff) {
            if (request.getStatus() == CustomerOrderStatus.DELIVERING) {
                throw new AccessDeniedException("Chỉ nhân viên giao hàng được phân công mới có quyền bắt đầu giao đơn");
            }
            if (!hasAnyOrderManagePermission(authentication)) {
                throw new AccessDeniedException("Bạn không có quyền điều phối trạng thái đơn hàng");
            }
        } else {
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
     * Admin cập nhật giá cho đơn hàng (đang chờ cập nhật giá hoặc chờ phân công).
     * Đơn giá tối thiểu 1.000 ₫. Sau khi cập nhật, đơn tự động sang PENDING.
     * POST /api/v1/customer-orders/{id}/quote
     */
    @PostMapping("/{id}/quote")
    @RequirePermission(PermissionCode.SALES_ORDER_CONFIRM)
    public ResponseEntity<ApiResponse<CustomerOrderResponse>> submitQuote(
            @PathVariable UUID id,
            @Valid @RequestBody QuoteRequest request,
            Authentication authentication
    ) {
        CustomerOrderResponse updated = customerOrderService.submitQuote(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Đã cập nhật giá cho đơn hàng thành công"));
    }

    /**
     * Xóa đơn đặt gas (Admin/nhân viên bị chặn ở mọi trạng thái; chỉ khách hàng mới xóa được đơn chưa xử lý của chính mình)
     * DELETE /api/v1/customer-orders/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOrder(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isStaff = isStaff(authentication);
        if (isStaff) {
            throw new AccessDeniedException("Quản trị viên và nhân viên không được phép xóa đơn đặt gas của khách hàng");
        }
        customerOrderService.deleteOrder(id, username, false);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa đơn đặt gas thành công"));
    }

    /**
     * Shipper nhận đơn hàng được phân công (ASSIGNED → DELIVERING)
     * PUT /api/v1/customer-orders/{id}/accept
     */
    @PutMapping("/{id}/accept")
    @RequirePermission(PermissionCode.DRIVER_OWN_DELIVERIES_VIEW)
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
    @RequirePermission(PermissionCode.DRIVER_OWN_DELIVERIES_VIEW)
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
     * Lấy danh sách đơn hàng được phân công cho shipper hiện tại
     * GET /api/v1/customer-orders/shipper/orders
     */
    @GetMapping("/shipper/orders")
    @RequirePermission(PermissionCode.DRIVER_OWN_DELIVERIES_VIEW)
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
        // Nhân viên = mọi vai trò trừ CUSTOMER (bao gồm OWNER, ACCOUNTANT, SHIPPER...)
        return authentication.getAuthorities().stream()
                .noneMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
    }

    private boolean hasAnyOrderManagePermission(Authentication authentication) {
        return hasAnyPermission(authentication,
                PermissionCode.SALES_ORDER_UPDATE,
                PermissionCode.SALES_ORDER_CONFIRM,
                PermissionCode.SALES_ORDER_CANCEL,
                PermissionCode.DELIVERY_ASSIGN);
    }

    /** Kiểm tra người dùng có ROLE_OWNER hoặc bất kỳ mã quyền nào trong danh sách. */
    private boolean hasAnyPermission(Authentication authentication, PermissionCode... permissions) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> {
                    String auth = a.getAuthority();
                    if ("ROLE_OWNER".equals(auth)) {
                        return true;
                    }
                    for (PermissionCode permission : permissions) {
                        if (permission.authority().equals(auth)) {
                            return true;
                        }
                    }
                    return false;
                });
    }
}
