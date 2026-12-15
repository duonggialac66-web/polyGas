package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CylinderDebtResponse;
import poly.duantn.dto.CylinderReconcileRequest;
import poly.duantn.dto.CylinderTransactionRequest;
import poly.duantn.dto.CylinderTransactionResponse;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.CylinderDebt;
import poly.duantn.entity.CylinderTransaction;
import poly.duantn.entity.enums.CylinderTransactionType;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.BadRequestException;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.CylinderService;

import java.util.List;
import java.util.UUID;

/**
 * Phase 4 - P4-4: API vỏ bình &amp; công nợ vỏ.
 *
 * <p>Tạm dùng role ADMIN/EMPLOYEE; Phase 6A sẽ đổi sang permission
 * {@code CYLINDER_MOVEMENT_VIEW}/{@code CYLINDER_MOVEMENT_RECORD}.</p>
 */
@RestController
@RequestMapping("/api/v1/cylinders")
@RequiredArgsConstructor
@Slf4j
public class CylinderController {

    private final CylinderService cylinderService;

    /**
     * GET /api/v1/cylinders/debts?customerId=
     */
    @GetMapping("/debts")
    @RequirePermission(PermissionCode.CYLINDER_MOVEMENT_VIEW)
    public ResponseEntity<ApiResponse<List<CylinderDebtResponse>>> getDebts(
            @RequestParam(required = false) UUID customerId) {
        List<CylinderDebtResponse> data = cylinderService.getDebts(customerId).stream()
                .map(CylinderDebtResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy công nợ vỏ thành công"));
    }

    /**
     * GET /api/v1/cylinders/transactions?customerId=&type=
     */
    @GetMapping("/transactions")
    @RequirePermission(PermissionCode.CYLINDER_MOVEMENT_VIEW)
    public ResponseEntity<ApiResponse<List<CylinderTransactionResponse>>> getTransactions(
            @RequestParam UUID customerId,
            @RequestParam(required = false) CylinderTransactionType type) {
        List<CylinderTransactionResponse> data = cylinderService.getTransactions(customerId, type).stream()
                .map(CylinderTransactionResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy sổ giao dịch vỏ thành công"));
    }

    /**
     * POST /api/v1/cylinders/transactions
     */
    @PostMapping("/transactions")
    @RequirePermission(PermissionCode.CYLINDER_MOVEMENT_RECORD)
    @Audit(action = "CYLINDER_TRANSACTION_RECORD", entity = "CylinderTransaction")
    public ResponseEntity<ApiResponse<CylinderTransactionResponse>> record(
            @Valid @RequestBody CylinderTransactionRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        CylinderTransaction tx;
        if (request.getType() == CylinderTransactionType.GIVE_OUT) {
            tx = cylinderService.recordGiveOut(
                    request.getCustomerId(), request.getOrderId(), request.getInventoryId(),
                    request.getCylinderType(), request.getQuantity(), request.getAmount(),
                    username, request.getIdempotencyKey());
        } else if (request.getType() == CylinderTransactionType.RETURN_IN) {
            tx = cylinderService.recordReturn(
                    request.getCustomerId(), request.getOrderId(), request.getInventoryId(),
                    request.getCylinderType(), request.getCondition(), request.getQuantity(),
                    request.getAmount(), username, request.getIdempotencyKey());
        } else {
            throw new BadRequestException(
                    "Chỉ hỗ trợ ghi GIVE_OUT/RETURN_IN tại API này. Điều chỉnh vui lòng dùng /reconcile.");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(CylinderTransactionResponse.fromEntity(tx),
                        "Ghi nhận giao dịch vỏ thành công"));
    }

    /**
     * POST /api/v1/cylinders/reconcile
     */
    @PostMapping("/reconcile")
    @RequirePermission(PermissionCode.CYLINDER_RECONCILE)
    @Audit(action = "CYLINDER_RECONCILE", entity = "CylinderDebt")
    public ResponseEntity<ApiResponse<CylinderDebtResponse>> reconcile(
            @Valid @RequestBody CylinderReconcileRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        CylinderDebt debt = cylinderService.reconcile(
                request.getCustomerId(), request.getCylinderType(),
                request.getActualQuantity(), request.getReason(), username);
        return ResponseEntity.ok(ApiResponse.ok(
                CylinderDebtResponse.fromEntity(debt), "Đối chiếu công nợ vỏ thành công"));
    }
}
