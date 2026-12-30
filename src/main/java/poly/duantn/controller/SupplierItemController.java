package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.SupplierItemRequest;
import poly.duantn.dto.SupplierItemResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.SupplierItemService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller quản lý ánh xạ Nhà cung cấp <-> Mặt hàng (/api/v1/supplier-items)
 */
@RestController
@RequestMapping("/api/v1/supplier-items")
@RequiredArgsConstructor
@Slf4j
public class SupplierItemController {

    private final SupplierItemService supplierItemService;

    /**
     * Danh sách mặt hàng của một nhà cung cấp
     * GET /api/v1/supplier-items?supplierId={id}
     */
    @GetMapping
    @RequirePermission(PermissionCode.SUPPLIER_VIEW)
    public ResponseEntity<ApiResponse<List<SupplierItemResponse>>> listBySupplier(
            @RequestParam UUID supplierId) {
        log.info("API GET /api/v1/supplier-items?supplierId={}", supplierId);
        List<SupplierItemResponse> items = supplierItemService.getBySupplier(supplierId);
        return ResponseEntity.ok(ApiResponse.ok(items));
    }

    /**
     * Thêm mới ánh xạ NCC - Mặt hàng
     * POST /api/v1/supplier-items
     */
    @PostMapping
    @RequirePermission(PermissionCode.SUPPLIER_UPDATE)
    @Audit(action = "SUPPLIER_ITEM_CREATE", entity = "SupplierItem")
    public ResponseEntity<ApiResponse<SupplierItemResponse>> create(
            @Valid @RequestBody SupplierItemRequest request
    ) {
        log.info("API POST /api/v1/supplier-items - supplier={}, gasType={}",
                request.getSupplierId(), request.getGasTypeName());
        SupplierItemResponse created = supplierItemService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm ánh xạ NCC-Mặt hàng thành công"));
    }

    /**
     * Cập nhật thông tin ánh xạ (giá, lead time, trạng thái...)
     * PUT /api/v1/supplier-items/{id}
     */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCode.SUPPLIER_UPDATE)
    @Audit(action = "SUPPLIER_ITEM_UPDATE", entity = "SupplierItem")
    public ResponseEntity<ApiResponse<SupplierItemResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody SupplierItemRequest request
    ) {
        log.info("API PUT /api/v1/supplier-items/{}", id);
        SupplierItemResponse updated = supplierItemService.update(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật ánh xạ NCC-Mặt hàng thành công"));
    }

    /**
     * Xóa ánh xạ NCC - Mặt hàng
     * DELETE /api/v1/supplier-items/{id}
     */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCode.SUPPLIER_UPDATE)
    @Audit(action = "SUPPLIER_ITEM_DELETE", entity = "SupplierItem")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        log.info("API DELETE /api/v1/supplier-items/{}", id);
        supplierItemService.delete(id);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa ánh xạ NCC-Mặt hàng thành công"));
    }
}
