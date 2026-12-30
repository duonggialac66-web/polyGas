package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.SupplierCylinderBalanceResponse;
import poly.duantn.dto.SupplierCylinderSummaryResponse;
import poly.duantn.dto.SupplierCylinderTransactionRequest;
import poly.duantn.dto.SupplierCylinderTransactionResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.SupplierCylinderService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller sổ công nợ vỏ bình với Nhà cung cấp (/api/v1/suppliers/**\/cylinders)
 */
@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@Slf4j
public class SupplierCylinderController {

    private final SupplierCylinderService supplierCylinderService;

    /**
     * Bảng đối chiếu công nợ vỏ của tất cả NCC
     * GET /api/v1/suppliers/cylinders/summary?keyword=...
     */
    @GetMapping("/cylinders/summary")
    @RequirePermission(
            value = {PermissionCode.CYLINDER_MOVEMENT_VIEW, PermissionCode.SUPPLIER_PAYABLE_VIEW},
            logical = RequirePermission.Logical.OR
    )
    public ResponseEntity<ApiResponse<List<SupplierCylinderSummaryResponse>>> getSummary(
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/suppliers/cylinders/summary - keyword={}", keyword);
        return ResponseEntity.ok(ApiResponse.ok(
                supplierCylinderService.getSummary(keyword),
                "Lấy sổ công nợ vỏ nhà cung cấp thành công"
        ));
    }

    /**
     * Lịch sử giao dịch vỏ của một NCC
     * GET /api/v1/suppliers/{supplierId}/cylinders
     */
    @GetMapping("/{supplierId}/cylinders")
    @RequirePermission(
            value = {PermissionCode.CYLINDER_MOVEMENT_VIEW, PermissionCode.SUPPLIER_PAYABLE_VIEW},
            logical = RequirePermission.Logical.OR
    )
    public ResponseEntity<ApiResponse<List<SupplierCylinderTransactionResponse>>> getHistory(
            @PathVariable UUID supplierId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                supplierCylinderService.getHistory(supplierId),
                "Lấy lịch sử vỏ nhà cung cấp thành công"
        ));
    }

    /**
     * Số dư công nợ vỏ theo từng loại bình của một NCC
     * GET /api/v1/suppliers/{supplierId}/cylinders/balances
     */
    @GetMapping("/{supplierId}/cylinders/balances")
    @RequirePermission(
            value = {PermissionCode.CYLINDER_MOVEMENT_VIEW, PermissionCode.SUPPLIER_PAYABLE_VIEW},
            logical = RequirePermission.Logical.OR
    )
    public ResponseEntity<ApiResponse<List<SupplierCylinderBalanceResponse>>> getBalances(
            @PathVariable UUID supplierId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                supplierCylinderService.getBalances(supplierId),
                "Lấy số dư công nợ vỏ theo loại bình thành công"
        ));
    }

    /**
     * Ghi nhận trả vỏ hoặc điều chỉnh số dư
     * POST /api/v1/suppliers/{supplierId}/cylinders
     */
    @PostMapping("/{supplierId}/cylinders")
    @RequirePermission(
            value = {PermissionCode.CYLINDER_MOVEMENT_RECORD, PermissionCode.SUPPLIER_PAYMENT_RECORD},
            logical = RequirePermission.Logical.OR
    )
    @Audit(action = "SUPPLIER_CYLINDER_TRANSACTION", entity = "SupplierCylinderTransaction")
    public ResponseEntity<ApiResponse<SupplierCylinderTransactionResponse>> recordTransaction(
            @PathVariable UUID supplierId,
            @Valid @RequestBody SupplierCylinderTransactionRequest request
    ) {
        log.info("API POST /api/v1/suppliers/{}/cylinders - type={}, change={}",
                supplierId, request.getTransactionType(), request.getQuantityChange());
        SupplierCylinderTransactionResponse created = supplierCylinderService.recordTransaction(supplierId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Đã ghi nhận giao dịch vỏ"));
    }
}
