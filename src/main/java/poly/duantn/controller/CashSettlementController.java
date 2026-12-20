package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CashSettlementRequest;
import poly.duantn.dto.CashSettlementResponse;
import poly.duantn.dto.CloseShiftRequest;
import poly.duantn.dto.SettlementReconcileRequest;
import poly.duantn.dto.ShiftDataResponse;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.SettlementStatus;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.CashSettlementService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-5: API đối soát ca thu tiền COD.
 *
 * <p>Tạm dùng role ADMIN/EMPLOYEE; Phase 6A sẽ đổi sang
 * {@code COD_RECONCILE}/{@code COD_SETTLEMENT_CONFIRM}.</p>
 */
@RestController
@RequestMapping("/api/v1/cash-settlements")
@RequiredArgsConstructor
@Slf4j
public class CashSettlementController {

    private final CashSettlementService cashSettlementService;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;

    /**
     * Mở phiếu đối soát ca cho shipper.
     * POST /api/v1/cash-settlements
     */
    @PostMapping
    @RequirePermission(PermissionCode.COD_RECONCILE)
    @Audit(action = "COD_SETTLEMENT_CREATE", entity = "CashSettlement")
    public ResponseEntity<ApiResponse<CashSettlementResponse>> create(
            @Valid @RequestBody CashSettlementRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/cash-settlements - shipper: {}, date: {}",
                request.getShipperId(), request.getSettlementDate());
        CashSettlement settlement = cashSettlementService.createSettlement(
                request.getShipperId(), request.getSettlementDate(), request.getNote(), username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(CashSettlementResponse.fromEntity(settlement), "Đã mở phiếu đối soát"));
    }

    /**
     * Ghi nhận số tiền shipper thực nộp và tính chênh lệch.
     * POST /api/v1/cash-settlements/{id}/reconcile
     */
    @PostMapping("/{id}/reconcile")
    @RequirePermission(PermissionCode.COD_RECONCILE)
    @Audit(action = "COD_SETTLEMENT_RECONCILE", entity = "CashSettlement")
    public ResponseEntity<ApiResponse<CashSettlementResponse>> reconcile(
            @PathVariable UUID id,
            @Valid @RequestBody SettlementReconcileRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        CashSettlement settlement = cashSettlementService.reconcile(
                id, request.getActualAmount(), request.getReason(), username);
        return ResponseEntity.ok(ApiResponse.ok(
                CashSettlementResponse.fromEntity(settlement), "Đã ghi nhận đối soát"));
    }

    /**
     * Kế toán/quản lý xác nhận phiếu đối soát.
     * POST /api/v1/cash-settlements/{id}/confirm
     */
    @PostMapping("/{id}/confirm")
    @RequirePermission(PermissionCode.COD_SETTLEMENT_CONFIRM)
    @Audit(action = "COD_SETTLEMENT_CONFIRM", entity = "CashSettlement")
    public ResponseEntity<ApiResponse<CashSettlementResponse>> confirm(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        CashSettlement settlement = cashSettlementService.confirm(id, username);
        return ResponseEntity.ok(ApiResponse.ok(
                CashSettlementResponse.fromEntity(settlement), "Đã xác nhận đối soát"));
    }

    /**
     * Từ chối phiếu đối soát (mở lại các giao dịch để lập phiếu mới).
     * POST /api/v1/cash-settlements/{id}/reject
     */
    @PostMapping("/{id}/reject")
    @RequirePermission(PermissionCode.COD_SETTLEMENT_CONFIRM)
    @Audit(action = "COD_SETTLEMENT_REJECT", entity = "CashSettlement")
    public ResponseEntity<ApiResponse<CashSettlementResponse>> reject(
            @PathVariable UUID id,
            @RequestBody(required = false) SettlementReconcileRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        String reason = request != null ? request.getReason() : null;
        CashSettlement settlement = cashSettlementService.reject(id, reason, username);
        return ResponseEntity.ok(ApiResponse.ok(
                CashSettlementResponse.fromEntity(settlement), "Đã từ chối đối soát"));
    }

    /**
     * Danh sách phiếu đối soát.
     * GET /api/v1/cash-settlements?status=&from=&to=
     */
    @GetMapping
    @RequirePermission(PermissionCode.COD_VIEW)
    public ResponseEntity<ApiResponse<List<CashSettlementResponse>>> search(
            @RequestParam(required = false) SettlementStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        List<CashSettlementResponse> data = cashSettlementService.search(status, from, to).stream()
                .map(CashSettlementResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy danh sách đối soát thành công"));
    }

    /**
     * Chi tiết một phiếu đối soát.
     * GET /api/v1/cash-settlements/{id}
     */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.COD_VIEW)
    public ResponseEntity<ApiResponse<CashSettlementResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                CashSettlementResponse.fromEntity(cashSettlementService.getById(id)),
                "Lấy phiếu đối soát thành công"));
    }

    // ============= Chốt ca nhân viên mới =============

    /**
     * Lấy dữ liệu ca làm việc của nhân viên (số đơn giao, tổng thu, tổng chi).
     * GET /api/v1/cash-settlements/shift-data?employeeId=&settlementDate=
     */
    @GetMapping("/shift-data")
    @RequirePermission(PermissionCode.COD_VIEW)
    public ResponseEntity<ApiResponse<ShiftDataResponse>> getShiftData(
            @RequestParam UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate settlementDate,
            Authentication authentication
    ) {
        enforceSelfShiftScope(employeeId, authentication);
        ShiftDataResponse data = cashSettlementService.getShiftData(employeeId, settlementDate);
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy dữ liệu ca làm việc thành công"));
    }

    /**
     * Chốt ca nhân viên: lưu số tiền thực nộp, tính chênh lệch, ghi nhận vào doanh thu.
     * POST /api/v1/cash-settlements/close-shift
     */
    @PostMapping("/close-shift")
    @RequirePermission(value = {PermissionCode.COD_RECONCILE, PermissionCode.COD_SHIFT_CLOSE}, logical = RequirePermission.Logical.OR)
    @Audit(action = "SHIFT_CLOSE", entity = "CashSettlement")
    public ResponseEntity<ApiResponse<CashSettlementResponse>> closeShift(
            @Valid @RequestBody CloseShiftRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/cash-settlements/close-shift - employee: {}, date: {}",
                request.getEmployeeId(), request.getSettlementDate());
        enforceSelfShiftScope(request.getEmployeeId(), authentication);
        CashSettlement settlement = cashSettlementService.closeShift(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(CashSettlementResponse.fromEntity(settlement), "Chốt ca thành công"));
    }

    /**
     * Nhân viên chỉ có quyền chốt ca (không có COD_RECONCILE) chỉ được xem/chốt ca
     * của chính mình. Kế toán/quản lý có COD_RECONCILE được thao tác cho mọi nhân viên.
     */
    private void enforceSelfShiftScope(UUID employeeId, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new AccessDeniedException("Không xác định được tài khoản đang đăng nhập");
        }
        User current = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Không tìm thấy tài khoản đang đăng nhập"));
        if (authorizationService.has(current.getId(), PermissionCode.COD_RECONCILE)) {
            return;
        }
        if (employeeId == null || !employeeId.equals(current.getId())) {
            throw new AccessDeniedException("Bạn chỉ được xem và chốt ca của chính mình");
        }
    }
}
