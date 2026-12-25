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
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.ExpenseRequest;
import poly.duantn.dto.ExpenseResponse;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.repository.UserRepository;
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
    private final UserRepository userRepository;

    /**
     * Shipper ghi nhận chi phí phát sinh trong ngày (xăng xe, ăn trưa... amount > 0)
     * POST /api/v1/expenses
     */
    @PostMapping
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    @Audit(action = "EXPENSE_CREATE", entity = "Expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @Valid @RequestBody ExpenseRequest request,
            Authentication authentication
    ) {
        User current = resolveCurrentUser(authentication);
        if (!canManageAllExpenses(authentication)) {
            if (current == null) {
                throw new AccessDeniedException("Không xác định được nhân viên đang đăng nhập");
            }
            // Shipper / nhân viên thường chỉ được ghi chi phí cho chính user_id của mình
            request.setEmployeeId(current.getId());
        } else if (request.getEmployeeId() == null && current != null) {
            request.setEmployeeId(current.getId());
        }
        log.info("API POST /api/v1/expenses - Ghi nhận chi phí cho nhân viên: {}, số tiền: {}",
                request != null ? request.getEmployeeId() : null,
                request != null ? request.getAmount() : null);
        ExpenseResponse created = expenseService.createExpense(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Ghi nhận chi phí thành công"));
    }

    /**
     * Xem các khoản chi trong ngày của shipper
     * GET /api/v1/expenses hoặc GET /api/v1/expenses/daily
     */
    @GetMapping({"", "/daily"})
    @RequirePermission(PermissionCode.EXPENSE_MANAGE)
    public ResponseEntity<ApiResponse<List<ExpenseResponse>>> getDailyExpenses(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication authentication
    ) {
        log.info("API GET /api/v1/expenses - employeeId: {}, date: {}", employeeId, date);
        UUID scopedEmployeeId = employeeId;
        if (!canManageAllExpenses(authentication)) {
            User current = resolveCurrentUser(authentication);
            if (current == null) {
                throw new AccessDeniedException("Không xác định được nhân viên đang đăng nhập");
            }
            if (employeeId != null && !current.getId().equals(employeeId)) {
                throw new AccessDeniedException("Bạn chỉ được xem chi phí của chính mình");
            }
            scopedEmployeeId = current.getId();
        }
        LocalDate queryDate = date != null ? date : LocalDate.now();
        List<ExpenseResponse> expenses = (scopedEmployeeId != null)
                ? expenseService.getDailyExpenses(scopedEmployeeId, queryDate)
                : expenseService.getExpensesByDate(queryDate);
        return ResponseEntity.ok(ApiResponse.ok(expenses, "Lấy danh sách chi phí trong ngày thành công"));
    }

    private User resolveCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return userRepository.findByUsername(authentication.getName()).orElse(null);
    }

    private boolean canManageAllExpenses(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> {
                    String auth = a.getAuthority();
                    return "ROLE_OWNER".equals(auth)
                            || "ROLE_ADMIN".equals(auth)
                            || "ROLE_ACCOUNTANT".equals(auth)
                            || PermissionCode.SALARY_MANAGE.authority().equals(auth)
                            || PermissionCode.COD_RECONCILE.authority().equals(auth)
                            || PermissionCode.FINANCIAL_DASHBOARD_VIEW.authority().equals(auth);
                });
    }
}
