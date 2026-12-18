package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.EmptyShellPurchaseRequest;
import poly.duantn.dto.EmptyShellPurchaseResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.EmptyShellPurchaseService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller nghiệp vụ mua vỏ bình rỗng (/api/v1/empty-shell-purchases).
 *
 * <p>Quyền dùng mã có sẵn trong catalog: ghi nhận phiếu mua vỏ cho ADMIN/OWNER (toàn quyền),
 * thủ kho (GOODS_RECEIPT_CREATE / INVENTORY_ADJUST_APPROVE) và kế toán (EXPENSE_MANAGE).</p>
 */
@RestController
@RequestMapping("/api/v1/empty-shell-purchases")
@RequiredArgsConstructor
@Slf4j
public class EmptyShellPurchaseController {

    private final EmptyShellPurchaseService emptyShellPurchaseService;

    @PostMapping
    @RequirePermission(
            value = {PermissionCode.INVENTORY_ADJUST_APPROVE, PermissionCode.EXPENSE_MANAGE,
                    PermissionCode.GOODS_RECEIPT_CREATE},
            logical = RequirePermission.Logical.OR)
    @Audit(action = "EMPTY_SHELL_PURCHASE_CREATE", entity = "EmptyShellPurchase")
    public ResponseEntity<ApiResponse<EmptyShellPurchaseResponse>> create(
            @Valid @RequestBody EmptyShellPurchaseRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/empty-shell-purchases - quantity={}, unitPrice={}, supplierId={}",
                request != null ? request.getQuantity() : null,
                request != null ? request.getUnitPrice() : null,
                request != null ? request.getSupplierId() : null);
        EmptyShellPurchaseResponse created = emptyShellPurchaseService.create(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Ghi nhận phiếu mua vỏ rỗng thành công"));
    }

    @GetMapping
    @RequirePermission(
            value = {PermissionCode.INVENTORY_VIEW, PermissionCode.EXPENSE_MANAGE,
                    PermissionCode.SUPPLIER_PAYABLE_VIEW, PermissionCode.INVENTORY_ADJUST_APPROVE},
            logical = RequirePermission.Logical.OR)
    public ResponseEntity<ApiResponse<List<EmptyShellPurchaseResponse>>> getAll(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) UUID supplierId
    ) {
        log.info("API GET /api/v1/empty-shell-purchases - from={}, to={}, supplierId={}",
                fromDate, toDate, supplierId);
        List<EmptyShellPurchaseResponse> data = emptyShellPurchaseService.getAll(fromDate, toDate, supplierId);
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy danh sách phiếu mua vỏ rỗng thành công"));
    }

    @GetMapping("/{id}")
    @RequirePermission(
            value = {PermissionCode.INVENTORY_VIEW, PermissionCode.EXPENSE_MANAGE,
                    PermissionCode.SUPPLIER_PAYABLE_VIEW, PermissionCode.INVENTORY_ADJUST_APPROVE},
            logical = RequirePermission.Logical.OR)
    public ResponseEntity<ApiResponse<EmptyShellPurchaseResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                emptyShellPurchaseService.getById(id), "Lấy chi tiết phiếu mua vỏ rỗng thành công"));
    }
}
