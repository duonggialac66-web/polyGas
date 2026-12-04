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
import poly.duantn.dto.CustomerPriceRequest;
import poly.duantn.dto.CustomerPriceResponse;
import poly.duantn.entity.Customer;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.service.CustomerPriceService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller quản lý Bảng Giá Riêng Từng Khách Hàng (/api/v1/customer-prices)
 */
@RestController
@RequestMapping("/api/v1/customer-prices")
@RequiredArgsConstructor
@Slf4j
public class CustomerPriceController {

    private final CustomerPriceService customerPriceService;
    private final CustomerRepository customerRepository;

    /**
     * Lấy danh sách bảng giá riêng (lọc theo customerId hoặc inventoryId)
     * GET /api/v1/customer-prices?customerId=...&inventoryId=...
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerPriceResponse>>> getCustomerPrices(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) UUID inventoryId,
            Authentication authentication
    ) {
        UUID effectiveCustomerId = customerId;
        if (!isStaff(authentication)) {
            Customer self = resolveSelfCustomer(authentication);
            effectiveCustomerId = self.getId();
        }
        List<CustomerPriceResponse> prices = customerPriceService.getCustomerPrices(effectiveCustomerId, inventoryId);
        return ResponseEntity.ok(ApiResponse.ok(prices, "Lấy danh sách giá riêng khách hàng thành công"));
    }

    /**
     * Xem chi tiết một cấu hình giá riêng
     * GET /api/v1/customer-prices/{id}
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE') or hasAuthority('PERM_MANAGE_CUSTOMERS')")
    public ResponseEntity<ApiResponse<CustomerPriceResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(customerPriceService.getCustomerPriceById(id), "Thành công"));
    }

    /**
     * Tra cứu nhanh giá áp dụng thực tế cho một khách hàng + loại bình
     * GET /api/v1/customer-prices/resolve?customerId=...&inventoryId=...
     */
    @GetMapping("/resolve")
    public ResponseEntity<ApiResponse<CustomerPriceResponse>> resolvePrice(
            @RequestParam(required = false) UUID customerId,
            @RequestParam UUID inventoryId,
            Authentication authentication
    ) {
        UUID effectiveCustomerId = customerId;
        if (!isStaff(authentication)) {
            Customer self = resolveSelfCustomer(authentication);
            effectiveCustomerId = self.getId();
        } else if (effectiveCustomerId == null) {
            throw new BadRequestException("Vui lòng truyền customerId cần tra cứu giá");
        }
        return ResponseEntity.ok(ApiResponse.ok(
                customerPriceService.resolvePrice(effectiveCustomerId, inventoryId),
                "Tra cứu giá áp dụng thành công"
        ));
    }

    /**
     * Tạo mới cấu hình giá riêng cho khách hàng
     * POST /api/v1/customer-prices
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE') or hasAuthority('PERM_MANAGE_CUSTOMERS')")
    public ResponseEntity<ApiResponse<CustomerPriceResponse>> create(
            @Valid @RequestBody CustomerPriceRequest request
    ) {
        log.info("API POST /api/v1/customer-prices - customerId={}, inventoryId={}, price={}",
                request.getCustomerId(), request.getInventoryId(), request.getCurrentPrice());
        CustomerPriceResponse created = customerPriceService.createCustomerPrice(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thiết lập giá riêng cho khách hàng thành công"));
    }

    /**
     * Cập nhật giá riêng theo ID (tự động lưu vết previousPrice)
     * PUT /api/v1/customer-prices/{id}
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE') or hasAuthority('PERM_MANAGE_CUSTOMERS')")
    public ResponseEntity<ApiResponse<CustomerPriceResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerPriceRequest request
    ) {
        log.info("API PUT /api/v1/customer-prices/{} - newPrice={}", id, request.getCurrentPrice());
        return ResponseEntity.ok(ApiResponse.ok(
                customerPriceService.updateCustomerPrice(id, request),
                "Cập nhật giá riêng thành công"
        ));
    }

    /**
     * Tạo mới hoặc cập nhật nhanh giá riêng theo cặp (customerId, inventoryId)
     * PUT /api/v1/customer-prices/upsert
     */
    @PutMapping("/upsert")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE') or hasAuthority('PERM_MANAGE_CUSTOMERS')")
    public ResponseEntity<ApiResponse<CustomerPriceResponse>> upsert(
            @Valid @RequestBody CustomerPriceRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                customerPriceService.upsertCustomerPrice(request),
                "Lưu cấu hình giá riêng thành công"
        ));
    }

    /**
     * Xóa cấu hình giá riêng theo ID (khách quay về dùng giá chuẩn)
     * DELETE /api/v1/customer-prices/{id}
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE') or hasAuthority('PERM_MANAGE_CUSTOMERS')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        customerPriceService.deleteCustomerPrice(id);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa cấu hình giá riêng thành công"));
    }

    private boolean isStaff(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())
                        || "ROLE_EMPLOYEE".equals(a.getAuthority())
                        || "PERM_MANAGE_CUSTOMERS".equals(a.getAuthority()));
    }

    private Customer resolveSelfCustomer(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new BadRequestException("Không xác định được tài khoản đăng nhập");
        }
        return customerRepository.findByUserUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ khách hàng cho tài khoản '" + authentication.getName() + "'"));
    }
}
