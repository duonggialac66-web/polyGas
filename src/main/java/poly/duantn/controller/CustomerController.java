package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CustomerAccountStatusRequest;
import poly.duantn.dto.CustomerProfileUpdateRequest;
import poly.duantn.dto.CustomerRequest;
import poly.duantn.dto.CustomerResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.CustomerService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller cho Quản lý Khách hàng & Tọa độ GPS (/api/v1/customers)
 */
@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Slf4j
public class CustomerController {

    private final CustomerService customerService;

    /**
     * Lấy toàn bộ danh bạ khách hàng
     * GET /api/v1/customers
     */
    @GetMapping
    @RequirePermission(PermissionCode.CUSTOMER_VIEW)
    public ResponseEntity<ApiResponse<List<CustomerResponse>>> getAllCustomers() {
        log.info("API GET /api/v1/customers - Lấy toàn bộ danh bạ khách hàng");
        List<CustomerResponse> customers = customerService.getAllCustomers();
        return ResponseEntity.ok(ApiResponse.ok(customers, "Lấy danh bạ khách hàng thành công"));
    }

    /**
     * Tìm kiếm khách hàng siêu tốc O(1) qua mã băm không dấu
     * GET /api/v1/customers/search?keyword=...
     */
    @GetMapping("/search")
    @RequirePermission(PermissionCode.CUSTOMER_VIEW)
    public ResponseEntity<ApiResponse<List<CustomerResponse>>> searchCustomers(
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/customers/search - keyword: {}", keyword);
        List<CustomerResponse> results = customerService.searchCustomers(keyword);
        return ResponseEntity.ok(ApiResponse.ok(results, "Tìm kiếm khách hàng thành công"));
    }

    /**
     * Thêm khách hàng mới, lưu tọa độ GPS để hỗ trợ bản đồ dẫn đường cho shipper
     * POST /api/v1/customers
     */
    @PostMapping
    @RequirePermission(PermissionCode.CUSTOMER_CREATE)
    public ResponseEntity<ApiResponse<CustomerResponse>> createCustomer(
            @Valid @RequestBody CustomerRequest request
    ) {
        log.info("API POST /api/v1/customers - Thêm khách hàng mới: {}", request != null ? request.getName() : null);
        CustomerResponse created = customerService.createCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm khách hàng mới thành công"));
    }

    /**
     * Khách hàng xem hồ sơ của chính mình (định danh từ JWT)
     * GET /api/v1/customers/me
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<CustomerResponse>> getMyProfile(Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API GET /api/v1/customers/me - user={}", username);
        CustomerResponse customer = customerService.getMyProfile(username);
        return ResponseEntity.ok(ApiResponse.ok(customer, "Lấy hồ sơ khách hàng thành công"));
    }

    /**
     * Khách hàng tự cập nhật hồ sơ (địa chỉ giao mặc định, SĐT, ghi chú)
     * PUT /api/v1/customers/me
     */
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateMyProfile(
            @Valid @RequestBody CustomerProfileUpdateRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API PUT /api/v1/customers/me - user={}", username);
        CustomerResponse updated = customerService.updateMyProfile(username, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật hồ sơ khách hàng thành công"));
    }

    /**
     * Chi tiết khách hàng theo ID
     * GET /api/v1/customers/{id}
     */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.CUSTOMER_VIEW)
    public ResponseEntity<ApiResponse<CustomerResponse>> getCustomerById(@PathVariable UUID id) {
        log.info("API GET /api/v1/customers/{}", id);
        CustomerResponse customer = customerService.getCustomerById(id);
        return ResponseEntity.ok(ApiResponse.ok(customer, "Lấy thông tin khách hàng thành công"));
    }

    /**
     * Admin cập nhật thông tin khách hàng theo ID
     * PUT /api/v1/customers/{id}
     */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCode.CUSTOMER_UPDATE)
    public ResponseEntity<ApiResponse<CustomerResponse>> updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerRequest request
    ) {
        log.info("API PUT /api/v1/customers/{} - Admin cập nhật khách hàng", id);
        CustomerResponse updated = customerService.updateCustomer(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật khách hàng thành công"));
    }

    /**
     * Admin khóa / mở khóa tài khoản đăng nhập Online (CUSTOMER) của khách hàng
     * PATCH /api/v1/customers/{id}/toggle-account-status
     */
    @PatchMapping("/{id}/toggle-account-status")
    @RequirePermission(PermissionCode.USER_DISABLE)
    @Audit(action = "CUSTOMER_ACCOUNT_STATUS_UPDATE", entity = "Customer")
    public ResponseEntity<ApiResponse<CustomerResponse>> toggleAccountStatus(
            @PathVariable UUID id,
            @RequestBody(required = false) CustomerAccountStatusRequest request
    ) {
        log.info("API PATCH /api/v1/customers/{}/toggle-account-status", id);
        String lockReason = request != null ? request.getLockReason() : null;
        CustomerResponse updated = customerService.toggleCustomerAccountStatus(id, lockReason);
        String message = "INACTIVE".equals(updated.getAccountStatus())
                ? "Đã tạm khóa tài khoản khách hàng"
                : "Đã mở khóa tài khoản khách hàng";
        return ResponseEntity.ok(ApiResponse.ok(updated, message));
    }
}
