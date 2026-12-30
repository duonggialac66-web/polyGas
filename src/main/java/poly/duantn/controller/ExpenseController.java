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
import poly.duantn.dto.CancelExpenseRequest;
import poly.duantn.dto.ExpenseRequest;
import poly.duantn.dto.ExpenseResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.ExpenseService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller cho Quản lý Chi phí Vận hành (/api/v1/expenses)
 */
@RestController
@RequestMapping("/api/v1/expenses")
@RequiredArgsConstructor
@Slf4j
public class ExpenseController {

    private final ExpenseService expenseService;

    /**
     * Ghi nhận chi phí phát sinh (xăng xe, ăn trưa... amount > 0).
     * Người tạo luôn được lấy từ tài khoản đăng nhập, bỏ qua employeeId do frontend gửi.
     * POST /api/v1/expenses
     */
    @PostMapping
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    @Audit(action = "EXPENSE_CREATE", entity = "Expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @Valid @RequestBody ExpenseRequest request,
            Authentication authentication
    ) {
        String username = requireUsername(authentication);
        log.info("API POST /api/v1/expenses - Tài khoản {} ghi nhận chi phí, số tiền: {}",
                username, request != null ? request.getAmount() : null);
        ExpenseResponse created = expenseService.createExpense(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Ghi nhận chi phí thành công"));
    }

    /**
     * Xem danh sách chi phí theo ngày.
     * GET /api/v1/expenses hoặc GET /api/v1/expenses/daily
     */
    @GetMapping({"", "/daily"})
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    public ResponseEntity<ApiResponse<List<ExpenseResponse>>> getDailyExpenses(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false, defaultValue = "false") boolean includeCancelled,
            Authentication authentication
    ) {
        String username = requireUsername(authentication);
        log.info("API GET /api/v1/expenses - user: {}, employeeId: {}, date: {}, includeCancelled: {}",
                username, employeeId, date, includeCancelled);
        List<ExpenseResponse> expenses = expenseService.getExpenses(date, employeeId, includeCancelled, username);
        return ResponseEntity.ok(ApiResponse.ok(expenses, "Lấy danh sách chi phí trong ngày thành công"));
    }

    /**
     * Sửa khoản chi phí đang có hiệu lực.
     * PUT /api/v1/expenses/{id}
     */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    @Audit(action = "EXPENSE_UPDATE", entity = "Expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpense(
            @PathVariable UUID id,
            @Valid @RequestBody ExpenseRequest request,
            Authentication authentication
    ) {
        String username = requireUsername(authentication);
        log.info("API PUT /api/v1/expenses/{} - user: {}", id, username);
        ExpenseResponse updated = expenseService.updateExpense(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật chi phí thành công"));
    }

    /**
     * Hủy khoản chi phí (chuyển trạng thái CANCELLED, lưu lý do).
     * POST /api/v1/expenses/{id}/cancel
     */
    @PostMapping("/{id}/cancel")
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    @Audit(action = "EXPENSE_CANCEL", entity = "Expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> cancelExpense(
            @PathVariable UUID id,
            @Valid @RequestBody CancelExpenseRequest request,
            Authentication authentication
    ) {
        String username = requireUsername(authentication);
        log.info("API POST /api/v1/expenses/{}/cancel - user: {}", id, username);
        ExpenseResponse cancelled = expenseService.cancelExpense(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(cancelled, "Hủy khoản chi phí thành công"));
    }

    private String requireUsername(Authentication authentication) {
        if (authentication == null
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Chưa xác thực");
        }
        return authentication.getName();
    }
}
