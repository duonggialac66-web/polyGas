package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.SupplierItemResponse;
import poly.duantn.dto.SupplierRequest;
import poly.duantn.dto.SupplierResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.SupplierItemService;
import poly.duantn.service.SupplierService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller quản lý Nhà cung cấp (/api/v1/suppliers)
 */
@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@Slf4j
public class SupplierController {

    private final SupplierService supplierService;
    private final SupplierItemService supplierItemService;

    /**
     * Lấy danh sách nhà cung cấp
     * GET /api/v1/suppliers?activeOnly=true&keyword=...
     */
    @GetMapping
    @RequirePermission(PermissionCode.SUPPLIER_VIEW)
    public ResponseEntity<ApiResponse<List<SupplierResponse>>> getAllSuppliers(
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/suppliers - activeOnly={}, keyword={}", activeOnly, keyword);
        List<SupplierResponse> suppliers = supplierService.getAllSuppliers(activeOnly, keyword);
        return ResponseEntity.ok(ApiResponse.ok(suppliers, "Lấy danh sách nhà cung cấp thành công"));
    }

    /**
     * Xem chi tiết một nhà cung cấp
     * GET /api/v1/suppliers/{id}
     */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.SUPPLIER_VIEW)
    public ResponseEntity<ApiResponse<SupplierResponse>> getSupplierById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                supplierService.getSupplierById(id),
                "Lấy thông tin nhà cung cấp thành công"
        ));
    }

    /**
     * Thêm mới nhà cung cấp
     * POST /api/v1/suppliers
     */
    @PostMapping
    @RequirePermission(PermissionCode.SUPPLIER_CREATE)
    public ResponseEntity<ApiResponse<SupplierResponse>> createSupplier(
            @Valid @RequestBody SupplierRequest request
    ) {
        log.info("API POST /api/v1/suppliers - name={}", request.getName());
        SupplierResponse created = supplierService.createSupplier(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm nhà cung cấp thành công"));
    }

    /**
     * Cập nhật thông tin nhà cung cấp
     * PUT /api/v1/suppliers/{id}
     */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCode.SUPPLIER_UPDATE)
    public ResponseEntity<ApiResponse<SupplierResponse>> updateSupplier(
            @PathVariable UUID id,
            @Valid @RequestBody SupplierRequest request
    ) {
        log.info("API PUT /api/v1/suppliers/{}", id);
        SupplierResponse updated = supplierService.updateSupplier(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật nhà cung cấp thành công"));
    }

    /**
     * Lấy danh sách mặt hàng do NCC cung cấp
     * GET /api/v1/suppliers/{id}/items
     */
    @GetMapping("/{id}/items")
    @RequirePermission(PermissionCode.SUPPLIER_VIEW)
    public ResponseEntity<ApiResponse<List<SupplierItemResponse>>> getItemsBySupplier(@PathVariable UUID id) {
        log.info("API GET /api/v1/suppliers/{}/items", id);
        List<SupplierItemResponse> items = supplierItemService.getBySupplier(id);
        return ResponseEntity.ok(ApiResponse.ok(items, "Lấy danh sách mặt hàng do NCC cung cấp thành công"));
    }

    /**
     * Xóa hoặc ngừng hoạt động nhà cung cấp
     * DELETE /api/v1/suppliers/{id}
     */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCode.SUPPLIER_UPDATE)
    public ResponseEntity<ApiResponse<Void>> deleteSupplier(@PathVariable UUID id) {
        log.info("API DELETE /api/v1/suppliers/{}", id);
        supplierService.deleteSupplier(id);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa nhà cung cấp thành công"));
    }
}
